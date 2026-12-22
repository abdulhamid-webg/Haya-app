package com.example.integration.permissions

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.example.domain.model.UsageAccessSummary
import java.util.Calendar

/**
 * Handles Usage Access permission checks, Android Settings launch,
 * and initializes the UsageStatsManager query foundation for Phase 2.
 */
class UsageAccessManager(private val context: Context) {

    fun isUsageAccessGranted(): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }

            if (mode == AppOpsManager.MODE_DEFAULT) {
                context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                mode == AppOpsManager.MODE_ALLOWED
            }
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Queries today's aggregate foreground duration using UsageStatsManager.
     * Prepares the exact pipeline for Phase 2 charts and per-app limit tracking.
     */
    fun getUsageSummary(): UsageAccessSummary {
        val granted = isUsageAccessGranted()
        if (!granted) {
            return UsageAccessSummary(
                isGranted = false,
                todayTotalMillis = 0L,
                trackedAppCount = 0,
                lastCheckedAtMillis = System.currentTimeMillis()
            )
        }

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return UsageAccessSummary(isGranted = true, lastCheckedAtMillis = System.currentTimeMillis())

        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val now = System.currentTimeMillis()

        return try {
            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                startOfDay,
                now
            ).orEmpty()

            val activeStats = stats.filter { it.totalTimeInForeground > 0L }
            val totalForeground = activeStats.sumOf { it.totalTimeInForeground }

            UsageAccessSummary(
                isGranted = true,
                todayTotalMillis = totalForeground,
                trackedAppCount = activeStats.map { it.packageName }.distinct().size,
                lastCheckedAtMillis = now
            )
        } catch (_: Throwable) {
            UsageAccessSummary(
                isGranted = true,
                todayTotalMillis = 0L,
                trackedAppCount = 0,
                lastCheckedAtMillis = now
            )
        }
    }

    /**
     * Returns today's aggregate foreground duration (ms) per package.
     * Used by the Phase 2 daily time-limit enforcement engine.
     */
    fun getPerAppUsageTodayMillis(): Map<String, Long> {
        if (!isUsageAccessGranted()) return emptyMap()

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return emptyMap()

        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val now = System.currentTimeMillis()

        return try {
            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                startOfDay,
                now
            ).orEmpty()

            stats
                .filter { it.totalTimeInForeground > 0L }
                .groupBy { it.packageName }
                .mapValues { (_, entries) -> entries.maxOfOrNull { it.totalTimeInForeground } ?: 0L }
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    fun getCurrentLocalDateIso(): String {
        return java.time.LocalDate.now().toString()
    }

    fun openUsageAccessSettings(): Boolean {
        val packageSpecific = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(packageSpecific)
            true
        } catch (_: Throwable) {
            try {
                val general = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(general)
                true
            } catch (_: Throwable) {
                false
            }
        }
    }
}
