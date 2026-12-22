package com.example.integration.deviceowner

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import com.example.domain.model.DeviceOwnerState
import com.example.domain.model.DeviceOwnerStatus
import com.example.domain.model.SuspensionResult
import com.example.integration.enforcement.ProtectedPackagesPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Wraps real Android DevicePolicyManager capabilities.
 * Clearly distinguishes between:
 *  - Device Owner Active
 *  - Device Owner Not Configured (capable device, not provisioned)
 *  - Device Owner Unavailable (missing DevicePolicyManager feature/system support)
 *
 * Shizuku does NOT automatically grant Device Owner privileges.
 */
class DeviceOwnerManager(private val context: Context) {

    val adminComponent: ComponentName = ComponentName(context, HayaDeviceAdminReceiver::class.java)

    private val dpm: DevicePolicyManager? =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager

    private val _state = MutableStateFlow(readCurrentState())
    val state: StateFlow<DeviceOwnerState> = _state.asStateFlow()

    val adbProvisioningCommand: String
        get() = "adb shell dpm set-device-owner ${context.packageName}/${adminComponent.className}"

    val qrProvisioningGuideJson: String
        get() = """
            {
              "android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME": "${context.packageName}/${adminComponent.className}",
              "android.app.extra.PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED": true,
              "android.app.extra.PROVISIONING_SKIP_ENCRYPTION": false
            }
        """.trimIndent()

    fun refreshState(): DeviceOwnerState {
        val current = readCurrentState()
        _state.value = current
        return current
    }

    private fun readCurrentState(): DeviceOwnerState {
        val now = System.currentTimeMillis()
        val hasDeviceAdminFeature = context.packageManager.hasSystemFeature(
            PackageManager.FEATURE_DEVICE_ADMIN
        )
        val manager = dpm
        if (!hasDeviceAdminFeature || manager == null) {
            return DeviceOwnerState(
                status = DeviceOwnerStatus.UNAVAILABLE,
                isAdminActive = false,
                isUninstallBlocked = false,
                canSuspendPackages = false,
                isDeviceProvisioned = isDeviceProvisioned(),
                componentNameFlat = adminComponent.flattenToString(),
                statusDetail = "Android Device Administration (DevicePolicyManager) is unavailable on this device.",
                lastCheckedAtMillis = now
            )
        }

        val isOwner = runCatching { manager.isDeviceOwnerApp(context.packageName) }.getOrDefault(false)
        val isAdmin = runCatching { manager.isAdminActive(adminComponent) }.getOrDefault(false)
        val isUninstallBlocked = if (isOwner) {
            runCatching { manager.isUninstallBlocked(adminComponent, context.packageName) }
                .getOrDefault(false)
        } else {
            false
        }

        val status = if (isOwner) DeviceOwnerStatus.ACTIVE else DeviceOwnerStatus.NOT_CONFIGURED
        val detail = when (status) {
            DeviceOwnerStatus.ACTIVE -> "Haya holds verified Android Device Owner privileges."
            DeviceOwnerStatus.NOT_CONFIGURED ->
                "Haya is not provisioned as Device Owner. Shizuku does not grant Device Owner privileges."
            DeviceOwnerStatus.UNAVAILABLE ->
                "Device Owner capabilities are unavailable on this device."
        }

        return DeviceOwnerState(
            status = status,
            isAdminActive = isAdmin,
            isUninstallBlocked = isUninstallBlocked,
            canSuspendPackages = isOwner,
            isDeviceProvisioned = isDeviceProvisioned(),
            componentNameFlat = adminComponent.flattenToString(),
            statusDetail = detail,
            lastCheckedAtMillis = now
        )
    }

    private fun isDeviceProvisioned(): Boolean {
        return runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.DEVICE_PROVISIONED, 0) == 1
        }.getOrDefault(true)
    }

    /**
     * Enables or disables self-uninstall protection using DevicePolicyManager.setUninstallBlocked()
     * and immediately verifies the actual policy state returned by Android.
     */
    fun setSelfUninstallBlocked(blocked: Boolean): Result<Boolean> {
        val manager = dpm
            ?: return Result.failure(IllegalStateException("DevicePolicyManager is unavailable on this device."))
        val isOwner = runCatching { manager.isDeviceOwnerApp(context.packageName) }.getOrDefault(false)
        if (!isOwner) {
            refreshState()
            return Result.failure(
                IllegalStateException("Device Owner privileges are required to block uninstallation.")
            )
        }

        return try {
            manager.setUninstallBlocked(adminComponent, context.packageName, blocked)
            val verified = manager.isUninstallBlocked(adminComponent, context.packageName)
            refreshState()
            if (verified == blocked) {
                Result.success(verified)
            } else {
                Result.failure(
                    IllegalStateException(
                        "Android did not confirm uninstall protection state (expected=$blocked, actual=$verified)."
                    )
                )
            }
        } catch (t: Throwable) {
            refreshState()
            Result.failure(t)
        }
    }

    /**
     * Suspends eligible packages using DevicePolicyManager.setPackagesSuspended().
     * Safeguards essential system packages, emergency dialer, launcher, Shizuku, and Haya.
     * Verifies the failed packages array returned by Android.
     */
    fun suspendPackages(packages: List<String>, suspend: Boolean): SuspensionResult {
        if (packages.isEmpty()) {
            return SuspensionResult(emptyList(), emptyList(), emptyList(), emptyList())
        }

        val (eligible, protectedSkipped) = if (suspend) {
            ProtectedPackagesPolicy.partitionEligible(context, packages)
        } else {
            packages.distinct() to emptyList()
        }

        val manager = dpm
            ?: return SuspensionResult(
                requestedPackages = packages,
                succeededPackages = emptyList(),
                failedPackages = eligible,
                protectedSkippedPackages = protectedSkipped,
                errorMessage = "DevicePolicyManager is unavailable on this device."
            )

        val isOwner = runCatching { manager.isDeviceOwnerApp(context.packageName) }.getOrDefault(false)
        if (!isOwner) {
            return SuspensionResult(
                requestedPackages = packages,
                succeededPackages = emptyList(),
                failedPackages = eligible,
                protectedSkippedPackages = protectedSkipped,
                errorMessage = "Device Owner is not active. App suspension requires legitimate Device Owner privileges."
            )
        }

        if (eligible.isEmpty()) {
            return SuspensionResult(
                requestedPackages = packages,
                succeededPackages = emptyList(),
                failedPackages = emptyList(),
                protectedSkippedPackages = protectedSkipped
            )
        }

        return try {
            val failedArray = manager.setPackagesSuspended(
                adminComponent,
                eligible.toTypedArray(),
                suspend
            )
            val failedSet = failedArray?.toSet().orEmpty()
            val succeeded = eligible.filterNot { it in failedSet }
            val failed = eligible.filter { it in failedSet }

            // Verify actual suspension state where supported on API 28+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val stillMismatched = succeeded.filter { pkg ->
                    val actual = runCatching {
                        manager.isPackageSuspended(adminComponent, pkg)
                    }.getOrNull()
                    actual != null && actual != suspend
                }
                val finalSucceeded = succeeded.filterNot { it in stillMismatched }
                val finalFailed = (failed + stillMismatched).distinct()
                SuspensionResult(
                    requestedPackages = packages,
                    succeededPackages = finalSucceeded,
                    failedPackages = finalFailed,
                    protectedSkippedPackages = protectedSkipped
                )
            } else {
                SuspensionResult(
                    requestedPackages = packages,
                    succeededPackages = succeeded,
                    failedPackages = failed,
                    protectedSkippedPackages = protectedSkipped
                )
            }
        } catch (t: Throwable) {
            SuspensionResult(
                requestedPackages = packages,
                succeededPackages = emptyList(),
                failedPackages = eligible,
                protectedSkippedPackages = protectedSkipped,
                errorMessage = t.localizedMessage ?: "setPackagesSuspended failed."
            )
        }
    }

    /**
     * Checks whether Android reports a package as currently suspended by Device Owner.
     */
    fun isPackageSuspended(packageName: String): Boolean {
        val manager = dpm ?: return false
        if (!runCatching { manager.isDeviceOwnerApp(context.packageName) }.getOrDefault(false)) {
            return false
        }
        return runCatching {
            manager.isPackageSuspended(adminComponent, packageName)
        }.getOrDefault(false)
    }

    /**
     * Owner-authorized safe Device Owner release procedure.
     * Always clears uninstall block first so the device owner is never trapped.
     */
    fun releaseDeviceOwner(): Result<Unit> {
        val manager = dpm
            ?: return Result.failure(IllegalStateException("DevicePolicyManager unavailable."))
        if (!runCatching { manager.isDeviceOwnerApp(context.packageName) }.getOrDefault(false)) {
            return Result.failure(IllegalStateException("Haya is not currently Device Owner."))
        }
        return try {
            runCatching {
                manager.setUninstallBlocked(adminComponent, context.packageName, false)
            }
            @Suppress("DEPRECATION")
            manager.clearDeviceOwnerApp(context.packageName)
            refreshState()
            Result.success(Unit)
        } catch (t: Throwable) {
            refreshState()
            Result.failure(t)
        }
    }
}
