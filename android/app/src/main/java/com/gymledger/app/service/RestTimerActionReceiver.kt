package com.gymledger.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gymledger.app.GymLedgerApp

class RestTimerActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? GymLedgerApp ?: return
        when (intent.action) {
            RestTimerService.ACTION_ADD_15 -> app.restTimerController.adjust(15)
            RestTimerService.ACTION_SKIP -> app.restTimerController.skip()
        }
    }
}
