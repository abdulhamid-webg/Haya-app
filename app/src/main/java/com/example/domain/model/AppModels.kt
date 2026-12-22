package com.example.domain.model

import android.graphics.drawable.Drawable

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val isLaunchable: Boolean,
    val versionName: String?,
    val icon: Drawable? = null
)

data class UsageAccessSummary(
    val isGranted: Boolean = false,
    val todayTotalMillis: Long = 0L,
    val trackedAppCount: Int = 0,
    val lastCheckedAtMillis: Long = 0L
) {
    val formattedTotal: String
        get() {
            val totalMinutes = (todayTotalMillis / 60_000L).coerceAtLeast(0L)
            val hours = totalMinutes / 60L
            val minutes = totalMinutes % 60L
            return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
        }
}

data class PermissionOverviewItem(
    val id: String,
    val title: String,
    val description: String,
    val isGranted: Boolean,
    val statusLabel: String,
    val isRequired: Boolean,
    val phaseNote: String
)
