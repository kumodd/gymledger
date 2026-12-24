package com.gymledger.app.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.gymledger.app.data.prefs.PersistedTimerPrefs
import com.gymledger.app.data.prefs.SettingsDataStore
import com.gymledger.app.domain.model.RestTimerState
import com.gymledger.app.domain.model.TimerPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.max

/**
 * Wall-clock Rest Timer State Machine (ADR-002, FR-030).
 * Derives remaining time strictly from persisted targetEndEpochMs so sleep/background suspension
 * never causes clock drift.
 */
class RestTimerController(
    private val context: Context,
    private val settingsDataStore: SettingsDataStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null

    private val _state = MutableStateFlow(RestTimerState())
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    init {
        scope.launch {
            restoreFromPersistence()
        }
    }

    suspend fun restoreFromPersistence() {
        val prefs = settingsDataStore.getTimer()
        val now = System.currentTimeMillis()
        when {
            prefs.endEpochMs != null -> {
                val remMs = prefs.endEpochMs - now
                if (remMs > 0L) {
                    _state.value = RestTimerState(
                        phase = TimerPhase.RUNNING,
                        endEpochMs = prefs.endEpochMs,
                        pausedRemainingMs = null,
                        totalDurationSec = prefs.totalDurationSec,
                        exerciseName = prefs.exerciseName,
                        remainingSec = ceil(remMs / 1000.0).toInt()
                    )
                    startTicker()
                } else {
                    clearToIdle()
                }
            }
            prefs.pausedRemainingMs != null && prefs.pausedRemainingMs > 0L -> {
                _state.value = RestTimerState(
                    phase = TimerPhase.PAUSED,
                    endEpochMs = null,
                    pausedRemainingMs = prefs.pausedRemainingMs,
                    totalDurationSec = prefs.totalDurationSec,
                    exerciseName = prefs.exerciseName,
                    remainingSec = ceil(prefs.pausedRemainingMs / 1000.0).toInt()
                )
                tickJob?.cancel()
            }
            else -> {
                _state.value = RestTimerState(phase = TimerPhase.IDLE)
                tickJob?.cancel()
            }
        }
    }

    fun start(durationSec: Int, exerciseName: String = _state.value.exerciseName) {
        val safeDur = durationSec.coerceIn(5, 3600)
        val now = System.currentTimeMillis()
        val endMs = now + safeDur * 1000L
        _state.value = RestTimerState(
            phase = TimerPhase.RUNNING,
            endEpochMs = endMs,
            pausedRemainingMs = null,
            totalDurationSec = safeDur,
            exerciseName = exerciseName,
            remainingSec = safeDur
        )
        scope.launch {
            settingsDataStore.saveTimer(PersistedTimerPrefs(endMs, null, safeDur, exerciseName))
        }
        startTicker()
        startForegroundServiceSafe(endMs, safeDur, exerciseName)
    }

    fun pause() {
        val cur = _state.value
        if (cur.phase != TimerPhase.RUNNING || cur.endEpochMs == null) return
        val remMs = max(0L, cur.endEpochMs - System.currentTimeMillis())
        tickJob?.cancel()
        _state.value = cur.copy(
            phase = TimerPhase.PAUSED,
            endEpochMs = null,
            pausedRemainingMs = remMs,
            remainingSec = ceil(remMs / 1000.0).toInt()
        )
        scope.launch {
            settingsDataStore.saveTimer(PersistedTimerPrefs(null, remMs, cur.totalDurationSec, cur.exerciseName))
        }
        stopForegroundServiceSafe()
    }

    fun resume() {
        val cur = _state.value
        if (cur.phase != TimerPhase.PAUSED || cur.pausedRemainingMs == null) return
        val endMs = System.currentTimeMillis() + cur.pausedRemainingMs
        val remSec = ceil(cur.pausedRemainingMs / 1000.0).toInt()
        _state.value = cur.copy(
            phase = TimerPhase.RUNNING,
            endEpochMs = endMs,
            pausedRemainingMs = null,
            remainingSec = remSec
        )
        scope.launch {
            settingsDataStore.saveTimer(PersistedTimerPrefs(endMs, null, cur.totalDurationSec, cur.exerciseName))
        }
        startTicker()
        startForegroundServiceSafe(endMs, cur.totalDurationSec, cur.exerciseName)
    }

    fun adjust(deltaSec: Int) {
        val cur = _state.value
        val now = System.currentTimeMillis()
        when (cur.phase) {
            TimerPhase.RUNNING -> {
                val oldEnd = cur.endEpochMs ?: return
                val newEnd = max(now, oldEnd + deltaSec * 1000L)
                val newTotal = max(cur.totalDurationSec, ceil((newEnd - now) / 1000.0).toInt())
                val remSec = ceil((newEnd - now) / 1000.0).toInt()
                if (remSec <= 0) {
                    onTimerComplete()
                    return
                }
                _state.value = cur.copy(
                    endEpochMs = newEnd,
                    totalDurationSec = newTotal,
                    remainingSec = remSec
                )
                scope.launch {
                    settingsDataStore.saveTimer(PersistedTimerPrefs(newEnd, null, newTotal, cur.exerciseName))
                }
                startForegroundServiceSafe(newEnd, newTotal, cur.exerciseName)
            }
            TimerPhase.PAUSED -> {
                val oldRem = cur.pausedRemainingMs ?: return
                val newRem = max(0L, oldRem + deltaSec * 1000L)
                val remSec = ceil(newRem / 1000.0).toInt()
                if (remSec <= 0) {
                    skip()
                    return
                }
                _state.value = cur.copy(
                    pausedRemainingMs = newRem,
                    totalDurationSec = max(cur.totalDurationSec, remSec),
                    remainingSec = remSec
                )
                scope.launch {
                    settingsDataStore.saveTimer(PersistedTimerPrefs(null, newRem, max(cur.totalDurationSec, remSec), cur.exerciseName))
                }
            }
            else -> Unit
        }
    }

    fun reset() {
        val cur = _state.value
        if (cur.phase == TimerPhase.IDLE) return
        start(cur.totalDurationSec, cur.exerciseName)
    }

    fun skip() {
        tickJob?.cancel()
        _state.value = RestTimerState(phase = TimerPhase.IDLE)
        scope.launch {
            settingsDataStore.saveTimer(PersistedTimerPrefs(null, null, _state.value.totalDurationSec, ""))
        }
        stopForegroundServiceSafe()
    }

    private fun clearToIdle() {
        tickJob?.cancel()
        _state.value = RestTimerState(phase = TimerPhase.IDLE)
        scope.launch {
            settingsDataStore.saveTimer(PersistedTimerPrefs(null, null, 90, ""))
        }
    }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (true) {
                val cur = _state.value
                if (cur.phase != TimerPhase.RUNNING || cur.endEpochMs == null) break
                val remMs = cur.endEpochMs - System.currentTimeMillis()
                if (remMs <= 0L) {
                    onTimerComplete()
                    break
                }
                val remSec = ceil(remMs / 1000.0).toInt()
                if (remSec != cur.remainingSec) {
                    _state.value = cur.copy(remainingSec = remSec)
                }
                delay(250L)
            }
        }
    }

    private fun onTimerComplete() {
        tickJob?.cancel()
        val exName = _state.value.exerciseName
        _state.value = RestTimerState(
            phase = TimerPhase.COMPLETED,
            endEpochMs = null,
            pausedRemainingMs = null,
            totalDurationSec = _state.value.totalDurationSec,
            exerciseName = exName,
            remainingSec = 0
        )
        scope.launch {
            settingsDataStore.saveTimer(PersistedTimerPrefs(null, null, _state.value.totalDurationSec, ""))
            val settings = settingsDataStore.getSettings()
            RestTimerService.postCompletionNotification(context, exName, settings.soundEnabled, settings.vibrateEnabled)
            delay(1200L)
            if (_state.value.phase == TimerPhase.COMPLETED) {
                _state.value = RestTimerState(phase = TimerPhase.IDLE)
            }
        }
        stopForegroundServiceSafe()
    }

    private fun startForegroundServiceSafe(endEpochMs: Long, totalSec: Int, exerciseName: String) {
        try {
            val intent = Intent(context, RestTimerService::class.java).apply {
                action = RestTimerService.ACTION_START
                putExtra(RestTimerService.EXTRA_END_EPOCH_MS, endEpochMs)
                putExtra(RestTimerService.EXTRA_TOTAL_SEC, totalSec)
                putExtra(RestTimerService.EXTRA_EXERCISE_NAME, exerciseName)
            }
            ContextCompat.startForegroundService(context, intent)
        } catch (_: Exception) {
            // Gracefully fall back to accurate in-app wall-clock timer if OS restricts FGS start
        }
    }

    private fun stopForegroundServiceSafe() {
        try {
            context.stopService(Intent(context, RestTimerService::class.java))
        } catch (_: Exception) {
            // Ignore
        }
    }
}
