package com.gymledger.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.gymledger.app.GymLedgerApp
import com.gymledger.app.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class RestTimerService : Service() {

    companion object {
        const val CHANNEL_ONGOING_ID = "gymledger_rest_ongoing"
        const val CHANNEL_COMPLETE_ID = "gymledger_rest_complete"
        const val NOTIF_ONGOING_ID = 4101
        const val NOTIF_COMPLETE_ID = 4102

        const val ACTION_START = "com.gymledger.app.timer.START"
        const val ACTION_ADD_15 = "com.gymledger.app.timer.ADD_15"
        const val ACTION_SKIP = "com.gymledger.app.timer.SKIP"

        const val EXTRA_END_EPOCH_MS = "extra_end_epoch_ms"
        const val EXTRA_TOTAL_SEC = "extra_total_sec"
        const val EXTRA_EXERCISE_NAME = "extra_exercise_name"

        fun ensureChannels(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val ongoing = NotificationChannel(
                CHANNEL_ONGOING_ID,
                "Active Rest Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live countdown while resting between sets."
                setShowBadge(false)
            }
            val complete = NotificationChannel(
                CHANNEL_COMPLETE_ID,
                "Rest Timer Complete",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when your rest interval reaches zero."
                enableVibration(true)
            }
            nm.createNotificationChannel(ongoing)
            nm.createNotificationChannel(complete)
        }

        fun postCompletionNotification(
            context: Context,
            exerciseName: String,
            soundEnabled: Boolean,
            vibrateEnabled: Boolean
        ) {
            ensureChannels(context)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPi = PendingIntent.getActivity(
                context, 0, launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val builder = NotificationCompat.Builder(context, CHANNEL_COMPLETE_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Rest Complete")
                .setContentText(if (exerciseName.isNotBlank()) "Time for your next set: $exerciseName" else "Ready for your next set!")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentPi)

            if (soundEnabled) {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                builder.setSound(uri)
            }
            try {
                nm.notify(NOTIF_COMPLETE_ID, builder.build())
            } catch (_: SecurityException) {
                // POST_NOTIFICATIONS not granted; in-app timer already completed
            }
            if (vibrateEnabled) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                        vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                        v?.vibrate(VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE))
                    }
                } catch (_: Exception) {
                    // Ignore
                }
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannels(this)
        val endEpochMs = intent?.getLongExtra(EXTRA_END_EPOCH_MS, 0L) ?: 0L
        val exName = intent?.getStringExtra(EXTRA_EXERCISE_NAME).orEmpty()
        if (endEpochMs <= System.currentTimeMillis()) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        val notif = buildOngoingNotification(endEpochMs, exName)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIF_ONGOING_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ONGOING_ID, notif)
            }
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }

        monitorJob?.cancel()
        monitorJob = scope.launch {
            val remaining = endEpochMs - System.currentTimeMillis()
            if (remaining > 0) delay(remaining)
            val app = applicationContext as? GymLedgerApp
            val settings = app?.settingsDataStore?.getSettings()
            postCompletionNotification(
                context = applicationContext,
                exerciseName = exName,
                soundEnabled = settings?.soundEnabled ?: true,
                vibrateEnabled = settings?.vibrateEnabled ?: true
            )
            stopForegroundCompat()
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun buildOngoingNotification(endEpochMs: Long, exerciseName: String): android.app.Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this, 0, launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val add15Pi = PendingIntent.getBroadcast(
            this, 1,
            Intent(this, RestTimerActionReceiver::class.java).apply { action = ACTION_ADD_15 },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val skipPi = PendingIntent.getBroadcast(
            this, 2,
            Intent(this, RestTimerActionReceiver::class.java).apply { action = ACTION_SKIP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ONGOING_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(if (exerciseName.isNotBlank()) "Rest • $exerciseName" else "Rest Timer")
            .setContentText("Counting down to next set")
            .setWhen(endEpochMs)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPi)
            .addAction(0, "+15s", add15Pi)
            .addAction(0, "Skip", skipPi)
            .build()
    }

    private fun stopForegroundCompat() {
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }
}
