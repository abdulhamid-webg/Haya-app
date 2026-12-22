package com.example.integration.shizuku

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import rikka.shizuku.Shizuku
import com.example.domain.model.ShizukuState

/**
 * Official Shizuku API integration layer.
 * Manages installation checks, binder lifecycle listeners, permission requests,
 * disconnection detection, reconnection, and graceful error reporting.
 *
 * Important: Shizuku provides scoped ADB/shell privileges via binder IPC—
 * it is NOT Android Device Owner management.
 */
class ShizukuManager(private val context: Context) {

    companion object {
        const val SHIZUKU_PACKAGE_NAME = "moe.shizuku.privileged.api"
        const val SHIZUKU_OFFICIAL_URL = "https://shizuku.rikka.app/"
        const val REQUEST_CODE_SHIZUKU_PERMISSION = 1041
    }

    private val _state = MutableStateFlow(ShizukuState())
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    private var listenersRegistered = false

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus(fromEvent = true)
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        _state.update { current ->
            current.copy(
                isBinderAlive = false,
                isPermissionGranted = false,
                serverVersion = null,
                serverUid = null,
                isChecking = false,
                lastError = "Shizuku service stopped or disconnected. Restart Shizuku to reconnect.",
                lastCheckedAtMillis = System.currentTimeMillis()
            )
        }
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQUEST_CODE_SHIZUKU_PERMISSION) {
                val granted = grantResult == PackageManager.PERMISSION_GRANTED
                _state.update { current ->
                    current.copy(
                        isPermissionGranted = granted,
                        permissionDeniedOnce = !granted,
                        isChecking = false,
                        lastError = if (granted) {
                            null
                        } else {
                            "Shizuku permission was denied. You can approve it anytime in the Shizuku app."
                        },
                        lastCheckedAtMillis = System.currentTimeMillis()
                    )
                }
                if (granted) {
                    refreshStatus(fromEvent = true)
                }
            }
        }

    fun startMonitoring() {
        if (!listenersRegistered) {
            try {
                Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
                Shizuku.addBinderDeadListener(binderDeadListener)
                Shizuku.addRequestPermissionResultListener(permissionResultListener)
                listenersRegistered = true
            } catch (t: Throwable) {
                _state.update {
                    it.copy(
                        lastError = "Unable to register Shizuku listeners: ${t.localizedMessage ?: "unknown error"}",
                        lastCheckedAtMillis = System.currentTimeMillis()
                    )
                }
            }
        }
        refreshStatus()
    }

    fun stopMonitoring() {
        if (!listenersRegistered) return
        try {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        } catch (_: Throwable) {
            // Safe cleanup if provider was torn down
        } finally {
            listenersRegistered = false
        }
    }

    fun isShizukuInstalled(): Boolean = getInstalledShizukuVersion() != null

    private fun getInstalledShizukuVersion(): String? {
        return try {
            val pm = context.packageManager
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(SHIZUKU_PACKAGE_NAME, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(SHIZUKU_PACKAGE_NAME, 0)
            }
            packageInfo.versionName ?: "Installed"
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: Throwable) {
            null
        }
    }

    fun refreshStatus(fromEvent: Boolean = false) {
        if (!fromEvent) {
            _state.update { it.copy(isChecking = true) }
        }

        val installedVersion = getInstalledShizukuVersion()
        val installed = installedVersion != null

        if (!installed) {
            _state.update {
                ShizukuState(
                    isInstalled = false,
                    installedVersionName = null,
                    isBinderAlive = false,
                    isPermissionGranted = false,
                    isChecking = false,
                    lastError = "Shizuku Manager is not installed on this device.",
                    lastCheckedAtMillis = System.currentTimeMillis()
                )
            }
            return
        }

        val binderAlive = try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }

        if (!binderAlive) {
            _state.update { current ->
                current.copy(
                    isInstalled = true,
                    installedVersionName = installedVersion,
                    isBinderAlive = false,
                    isPreV11 = false,
                    isPermissionGranted = false,
                    serverVersion = null,
                    serverUid = null,
                    isChecking = false,
                    lastError = "Shizuku is installed, but its background service is not running.",
                    lastCheckedAtMillis = System.currentTimeMillis()
                )
            }
            return
        }

        try {
            val preV11 = Shizuku.isPreV11()
            val permissionGranted = if (preV11) {
                false
            } else {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }
            val shouldShowRationale = if (!preV11 && !permissionGranted) {
                Shizuku.shouldShowRequestPermissionRationale()
            } else {
                false
            }
            val serverVersion = runCatching { Shizuku.getVersion() }.getOrNull()
            val serverUid = if (permissionGranted) {
                runCatching { Shizuku.getUid() }.getOrNull()
            } else {
                null
            }

            _state.update { current ->
                current.copy(
                    isInstalled = true,
                    installedVersionName = installedVersion,
                    isBinderAlive = true,
                    isPreV11 = preV11,
                    isPermissionGranted = permissionGranted,
                    shouldShowRationale = shouldShowRationale,
                    permissionDeniedOnce = if (permissionGranted) false else current.permissionDeniedOnce,
                    serverVersion = serverVersion,
                    serverUid = serverUid,
                    isChecking = false,
                    lastError = if (preV11) {
                        "Your Shizuku version is too old (pre-v11). Please update Shizuku."
                    } else {
                        null
                    },
                    lastCheckedAtMillis = System.currentTimeMillis()
                )
            }
        } catch (t: Throwable) {
            _state.update { current ->
                current.copy(
                    isInstalled = true,
                    installedVersionName = installedVersion,
                    isBinderAlive = false,
                    isPermissionGranted = false,
                    serverVersion = null,
                    serverUid = null,
                    isChecking = false,
                    lastError = "Binder communication failed: ${t.localizedMessage ?: "service unavailable"}",
                    lastCheckedAtMillis = System.currentTimeMillis()
                )
            }
        }
    }

    /**
     * Triggers the real official Shizuku runtime authorization dialog.
     * Never fakes a granted result.
     */
    fun requestPermission(): Result<Unit> {
        refreshStatus()
        val current = _state.value
        if (!current.isInstalled) {
            return Result.failure(IllegalStateException("Install Shizuku first before requesting authorization."))
        }
        if (!current.isBinderAlive) {
            return Result.failure(IllegalStateException("Start the Shizuku service before requesting authorization."))
        }
        if (current.isPreV11) {
            return Result.failure(IllegalStateException("Shizuku v11 or newer is required for runtime authorization."))
        }
        if (current.isPermissionGranted) {
            return Result.success(Unit)
        }

        return try {
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU_PERMISSION)
            Result.success(Unit)
        } catch (t: Throwable) {
            val message = "Failed to request Shizuku authorization: ${t.localizedMessage ?: "unknown error"}"
            _state.update { it.copy(lastError = message, lastCheckedAtMillis = System.currentTimeMillis()) }
            Result.failure(t)
        }
    }

    fun openShizukuApp(): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE_NAME)
            ?: return false
        return try {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun openShizukuWebsite(): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(SHIZUKU_OFFICIAL_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun openDeveloperOptions(): Boolean {
        return try {
            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            try {
                val fallback = Intent(android.provider.Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                true
            } catch (_: Throwable) {
                false
            }
        }
    }
}
