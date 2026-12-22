package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "managed_apps")
data class ManagedAppEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val isSystemApp: Boolean,
    val isProtected: Boolean = false,
    val isSuspendedByHaya: Boolean = false,
    val suspensionReason: String? = null,
    val lastAttemptSucceeded: Boolean = true,
    val lastError: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_time_limits")
data class AppTimeLimitEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val dailyLimitMinutes: Int,
    val isEnabled: Boolean = true,
    val todayUsageMillis: Long = 0L,
    val lastResetDateIso: String = "",
    val isLimitSuspended: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val mode: String, // "NORMAL" or "STRICT"
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationMinutes: Int,
    val status: String, // "ACTIVE", "COMPLETED", "CANCELLED", "INTERRUPTED"
    val strictLockActive: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "focus_session_packages",
    primaryKeys = ["sessionId", "packageName"]
)
data class FocusSessionPackageEntity(
    val sessionId: Long,
    val packageName: String,
    val appLabel: String
)

@Entity(tableName = "scheduled_restrictions")
data class ScheduledRestrictionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val startMinuteOfDay: Int, // 0..1439
    val endMinuteOfDay: Int,   // 0..1439 (supports overnight if end <= start)
    val daysOfWeekCsv: String, // e.g., "1,2,3,4,5" (Calendar.MONDAY=2..SATURDAY=7, SUNDAY=1 OR ISO 1=Mon..7=Sun)
    val targetPackagesCsv: String,
    val isEnabled: Boolean = true,
    val triggerFocusMode: Boolean = false,
    val isCurrentlyActive: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "restriction_history")
data class RestrictionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long = System.currentTimeMillis(),
    val category: String,
    val packageName: String? = null,
    val appLabel: String? = null,
    val action: String,
    val succeeded: Boolean,
    val details: String
)

@Entity(tableName = "self_protection_state")
data class SelfProtectionEntity(
    @PrimaryKey val id: Int = 1,
    val desiredUninstallBlocked: Boolean = false,
    val verifiedUninstallBlocked: Boolean = false,
    val lastVerifiedAtMillis: Long = 0L,
    val lastError: String? = null
)
