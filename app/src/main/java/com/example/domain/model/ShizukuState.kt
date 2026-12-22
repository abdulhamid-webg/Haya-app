package com.example.domain.model

enum class ShizukuConnectionPhase {
    NOT_INSTALLED,
    SERVICE_STOPPED,
    PERMISSION_REQUIRED,
    PERMISSION_DENIED,
    CONNECTED
}

/**
 * Snapshot of the real live state of Shizuku on this device.
 * Never assumes cached onboarding completion implies a live connection.
 */
data class ShizukuState(
    val isInstalled: Boolean = false,
    val installedVersionName: String? = null,
    val isBinderAlive: Boolean = false,
    val isPreV11: Boolean = false,
    val isPermissionGranted: Boolean = false,
    val shouldShowRationale: Boolean = false,
    val permissionDeniedOnce: Boolean = false,
    val serverVersion: Int? = null,
    val serverUid: Int? = null,
    val isChecking: Boolean = false,
    val lastError: String? = null,
    val lastCheckedAtMillis: Long = 0L
) {
    val phase: ShizukuConnectionPhase
        get() = when {
            !isInstalled -> ShizukuConnectionPhase.NOT_INSTALLED
            !isBinderAlive -> ShizukuConnectionPhase.SERVICE_STOPPED
            isPermissionGranted -> ShizukuConnectionPhase.CONNECTED
            permissionDeniedOnce -> ShizukuConnectionPhase.PERMISSION_DENIED
            else -> ShizukuConnectionPhase.PERMISSION_REQUIRED
        }

    val privilegeLabel: String?
        get() = when (serverUid) {
            0 -> "Root (UID 0)"
            2000 -> "ADB Shell (UID 2000)"
            null -> null
            else -> "UID $serverUid"
        }

    val isReady: Boolean
        get() = isInstalled && isBinderAlive && isPermissionGranted
}
