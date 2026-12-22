package com.example.data.repository

import com.example.data.local.SelectedAppDao
import com.example.data.local.SelectedAppEntity
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.ShizukuState
import com.example.domain.model.UsageAccessSummary
import com.example.integration.apps.InstalledAppsDataSource
import com.example.integration.permissions.UsageAccessManager
import com.example.integration.shizuku.ShizukuManager
import com.example.data.preferences.HayaPreferencesDataSource
import com.example.data.preferences.HayaUserPreferences
import com.example.data.preferences.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class ShizukuRepository(private val manager: ShizukuManager) {
    val state: StateFlow<ShizukuState> = manager.state
    fun startMonitoring() = manager.startMonitoring()
    fun stopMonitoring() = manager.stopMonitoring()
    fun refreshStatus() = manager.refreshStatus()
    fun requestPermission(): Result<Unit> = manager.requestPermission()
    fun openShizukuApp(): Boolean = manager.openShizukuApp()
    fun openShizukuWebsite(): Boolean = manager.openShizukuWebsite()
    fun openDeveloperOptions(): Boolean = manager.openDeveloperOptions()
}

class UsageAccessRepository(private val manager: UsageAccessManager) {
    fun isGranted(): Boolean = manager.isUsageAccessGranted()
    fun getUsageSummary(): UsageAccessSummary = manager.getUsageSummary()
    fun openUsageAccessSettings(): Boolean = manager.openUsageAccessSettings()
}

class InstalledAppsRepository(
    private val dataSource: InstalledAppsDataSource,
    private val selectedAppDao: SelectedAppDao
) {
    val selectedPackages: Flow<List<String>> = selectedAppDao.observeSelectedPackages()
    val selectedCount: Flow<Int> = selectedAppDao.observeSelectedCount()
    val selectedEntities: Flow<List<SelectedAppEntity>> = selectedAppDao.observeSelectedApps()

    suspend fun discoverLaunchableApps(): List<InstalledAppInfo> = dataSource.loadLaunchableApps()

    suspend fun toggleSelection(app: InstalledAppInfo, currentlySelected: Boolean) {
        if (currentlySelected) {
            selectedAppDao.deleteByPackage(app.packageName)
        } else {
            selectedAppDao.upsertApp(
                SelectedAppEntity(
                    packageName = app.packageName,
                    appLabel = app.label,
                    isSystemApp = app.isSystemApp
                )
            )
        }
    }

    suspend fun replaceSelection(apps: List<InstalledAppInfo>) {
        selectedAppDao.clearAll()
        if (apps.isNotEmpty()) {
            selectedAppDao.upsertApps(
                apps.map {
                    SelectedAppEntity(
                        packageName = it.packageName,
                        appLabel = it.label,
                        isSystemApp = it.isSystemApp
                    )
                }
            )
        }
    }
}

class PreferencesRepository(private val dataSource: HayaPreferencesDataSource) {
    val preferences: Flow<HayaUserPreferences> = dataSource.preferencesFlow
    suspend fun setOnboardingCompleted(completed: Boolean) =
        dataSource.setOnboardingCompleted(completed)
    suspend fun setThemeMode(mode: ThemeMode) = dataSource.setThemeMode(mode)
    suspend fun setLastShizukuVerified(timestampMillis: Long) =
        dataSource.setLastShizukuVerified(timestampMillis)
    suspend fun setUsageAccessPrompted(prompted: Boolean) =
        dataSource.setUsageAccessPrompted(prompted)
    suspend fun setDeviceOwnerRemovalRequestedAt(timestampMillis: Long) =
        dataSource.setDeviceOwnerRemovalRequestedAt(timestampMillis)
}
