package com.example.integration.enforcement

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.HayaApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Reconciles persisted restrictions after device reboot, package update,
 * system time change, timezone change, or local date change.
 */
class EnforcementBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val app = context.applicationContext as? HayaApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.enforcementEngine.reconcile(triggerReason = action)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/**
 * Handles AlarmManager wakeup events for focus session expiration,
 * midnight daily limit reset, and periodic schedule/limit reconciliation.
 */
class EnforcementAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: EnforcementScheduler.ACTION_RECONCILE
        val app = context.applicationContext as? HayaApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.enforcementEngine.reconcile(triggerReason = action)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
