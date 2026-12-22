package com.example.integration.enforcement

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

/**
 * Schedules reliable AlarmManager triggers for:
 *  - Focus session expiration
 *  - Local midnight daily time-limit reset
 *  - Periodic reconciliation check (time limits & schedule windows)
 *
 * Uses exact alarms only when permitted on API 31+; otherwise falls back cleanly
 * to setAndAllowWhileIdle() without requesting restricted exact-alarm permissions.
 */
class EnforcementScheduler(private val context: Context) {

    companion object {
        const val ACTION_RECONCILE = "com.example.haya.ACTION_ENFORCEMENT_RECONCILE"
        const val ACTION_FOCUS_EXPIRED = "com.example.haya.ACTION_FOCUS_EXPIRED"
        const val ACTION_MIDNIGHT_RESET = "com.example.haya.ACTION_MIDNIGHT_RESET"

        private const val REQ_RECONCILE = 2001
        private const val REQ_FOCUS_EXPIRED = 2002
        private const val REQ_MIDNIGHT_RESET = 2003
        private const val RECONCILE_INTERVAL_MS = 15L * 60L * 1000L
    }

    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun scheduleFocusExpiration(endTimeMillis: Long) {
        val manager = alarmManager ?: return
        val triggerAt = endTimeMillis.coerceAtLeast(System.currentTimeMillis() + 5_000L)
        val pending = createReceiverPendingIntent(ACTION_FOCUS_EXPIRED, REQ_FOCUS_EXPIRED)
        scheduleSafeWakeup(manager, triggerAt, pending)
    }

    fun cancelFocusExpiration() {
        val manager = alarmManager ?: return
        val pending = createReceiverPendingIntent(ACTION_FOCUS_EXPIRED, REQ_FOCUS_EXPIRED)
        runCatching { manager.cancel(pending) }
    }

    fun scheduleNextMidnightReset() {
        val manager = alarmManager ?: return
        val midnight = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 1)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val pending = createReceiverPendingIntent(ACTION_MIDNIGHT_RESET, REQ_MIDNIGHT_RESET)
        scheduleSafeWakeup(manager, midnight, pending)
    }

    fun scheduleNextReconcilePulse() {
        val manager = alarmManager ?: return
        val next = System.currentTimeMillis() + RECONCILE_INTERVAL_MS
        val pending = createReceiverPendingIntent(ACTION_RECONCILE, REQ_RECONCILE)
        runCatching {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
        }
    }

    private fun scheduleSafeWakeup(
        manager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                manager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            runCatching {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: Throwable) {
            // Best-effort scheduling
        }
    }

    private fun createReceiverPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, EnforcementAlarmReceiver::class.java).apply {
            this.action = action
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }
}
