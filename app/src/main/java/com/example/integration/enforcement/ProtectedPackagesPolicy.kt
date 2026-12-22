package com.example.integration.enforcement

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

/**
 * Safeguard list protecting essential Android system components, emergency calling,
 * default home launcher, Shizuku, and Haya itself from ever being suspended.
 */
object ProtectedPackagesPolicy {

    private val STATIC_PROTECTED_PACKAGES = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.emergency",
        "com.google.android.dialer",
        "com.android.dialer",
        "com.samsung.android.dialer",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.providers.settings",
        "com.android.providers.telephony",
        "com.android.providers.contacts",
        "com.android.keychain",
        "moe.shizuku.privileged.api"
    )

    fun isProtected(packageName: String, selfPackageName: String, launcherPackage: String? = null): Boolean {
        if (packageName == selfPackageName) return true
        if (launcherPackage != null && packageName == launcherPackage) return true
        if (packageName in STATIC_PROTECTED_PACKAGES) return true
        if (packageName.contains("emergency", ignoreCase = true)) return true
        if (packageName.contains("telecom", ignoreCase = true)) return true
        return false
    }

    fun resolveDefaultLauncherPackage(context: Context): String? {
        return try {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(
                    homeIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolved?.activityInfo?.packageName
        } catch (_: Throwable) {
            null
        }
    }

    fun partitionEligible(
        context: Context,
        packages: List<String>
    ): Pair<List<String>, List<String>> {
        val launcher = resolveDefaultLauncherPackage(context)
        val selfPkg = context.packageName
        val eligible = mutableListOf<String>()
        val protectedList = mutableListOf<String>()

        packages.distinct().forEach { pkg ->
            if (isProtected(pkg, selfPkg, launcher)) {
                protectedList.add(pkg)
            } else {
                eligible.add(pkg)
            }
        }
        return eligible to protectedList
    }
}
