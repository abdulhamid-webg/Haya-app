package com.example.domain.model

enum class DeviceOwnerStatus {
    ACTIVE,
    NOT_CONFIGURED,
    UNAVAILABLE
}

data class DeviceOwnerState(
    val status: DeviceOwnerStatus = DeviceOwnerStatus.NOT_CONFIGURED,
    val isAdminActive: Boolean = false,
    val isUninstallBlocked: Boolean = false,
    val canSuspendPackages: Boolean = false,
    val isDeviceProvisioned: Boolean = false,
    val componentNameFlat: String = "",
    val statusDetail: String = "",
    val lastCheckedAtMillis: Long = 0L
) {
    val isDeviceOwnerActive: Boolean
        get() = status == DeviceOwnerStatus.ACTIVE
}

data class SuspensionResult(
    val requestedPackages: List<String>,
    val succeededPackages: List<String>,
    val failedPackages: List<String>,
    val protectedSkippedPackages: List<String>,
    val errorMessage: String? = null
) {
    val allSucceeded: Boolean
        get() = failedPackages.isEmpty() && errorMessage == null
}

enum class FocusSessionMode {
    NORMAL,
    STRICT
}

enum class FocusSessionStatus {
    ACTIVE,
    COMPLETED,
    CANCELLED,
    INTERRUPTED
}

enum class SelfProtectionStatus {
    PROTECTED,
    NOT_PROTECTED,
    DEVICE_OWNER_REQUIRED
}

enum class EnforcementEventCategory {
    DEVICE_OWNER,
    SELF_PROTECTION,
    APP_SUSPENSION,
    TIME_LIMIT,
    FOCUS_MODE,
    STRICT_FOCUS,
    SCHEDULE,
    REBOOT_RECOVERY,
    SHIZUKU,
    USAGE_ACCESS
}

data class InterventionPayload(
    val title: String,
    val reason: String,
    val remainingMillis: Long?,
    val focusSessionName: String? = null,
    val isStrictMode: Boolean = false,
    val usesSystemSuspensionDialog: Boolean = true
)
