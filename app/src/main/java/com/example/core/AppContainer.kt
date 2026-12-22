package com.example.core

import android.content.Context
import com.example.data.local.HayaDatabase
import com.example.data.preferences.HayaPreferencesDataSource
import com.example.data.repository.DeviceControlRepository
import com.example.data.repository.InstalledAppsRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ShizukuRepository
import com.example.data.repository.UsageAccessRepository
import com.example.integration.apps.InstalledAppsDataSource
import com.example.integration.deviceowner.DeviceOwnerManager
import com.example.integration.enforcement.EnforcementEngine
import com.example.integration.enforcement.EnforcementScheduler
import com.example.integration.permissions.UsageAccessManager
import com.example.integration.shizuku.ShizukuManager

/**
 * Constructor dependency container extended for Phase 2 while preserving all Phase 1 services.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: HayaDatabase by lazy { HayaDatabase.getInstance(appContext) }
    private val preferencesDataSource: HayaPreferencesDataSource by lazy {
        HayaPreferencesDataSource(appContext)
    }
    private val shizukuManager: ShizukuManager by lazy { ShizukuManager(appContext) }
    private val usageAccessManager: UsageAccessManager by lazy { UsageAccessManager(appContext) }
    private val installedAppsDataSource: InstalledAppsDataSource by lazy {
        InstalledAppsDataSource(appContext)
    }

    val deviceOwnerManager: DeviceOwnerManager by lazy { DeviceOwnerManager(appContext) }
    val enforcementScheduler: EnforcementScheduler by lazy { EnforcementScheduler(appContext) }
    val enforcementEngine: EnforcementEngine by lazy {
        EnforcementEngine(
            context = appContext,
            database = database,
            deviceOwnerManager = deviceOwnerManager,
            usageAccessManager = usageAccessManager,
            scheduler = enforcementScheduler,
            preferencesDataSource = preferencesDataSource
        )
    }

    val backupRestoreManager: com.example.integration.backup.BackupRestoreManager by lazy {
        com.example.integration.backup.BackupRestoreManager(
            database = database,
            preferencesDataSource = preferencesDataSource
        )
    }

    val shizukuRepository: ShizukuRepository by lazy { ShizukuRepository(shizukuManager) }
    val usageAccessRepository: UsageAccessRepository by lazy {
        UsageAccessRepository(usageAccessManager)
    }
    val installedAppsRepository: InstalledAppsRepository by lazy {
        InstalledAppsRepository(installedAppsDataSource, database.selectedAppDao())
    }
    val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepository(preferencesDataSource)
    }
    val deviceControlRepository: DeviceControlRepository by lazy {
        DeviceControlRepository(
            deviceOwnerManager = deviceOwnerManager,
            enforcementEngine = enforcementEngine,
            scheduler = enforcementScheduler,
            managedAppDao = database.managedAppDao(),
            appTimeLimitDao = database.appTimeLimitDao(),
            focusSessionDao = database.focusSessionDao(),
            scheduledRestrictionDao = database.scheduledRestrictionDao(),
            restrictionHistoryDao = database.restrictionHistoryDao(),
            selfProtectionDao = database.selfProtectionDao()
        )
    }
    val phase3Repository: com.example.data.repository.Phase3Repository by lazy {
        com.example.data.repository.Phase3Repository(
            preferencesDataSource = preferencesDataSource,
            quranDao = database.quranDao(),
            hadithDao = database.hadithDao(),
            dhikrDao = database.dhikrDao(),
            reminderDao = database.islamicReminderDao(),
            salahScheduleDao = database.salahFocusScheduleDao(),
            detoxSessionDao = database.detoxSessionDao(),
            backupRestoreManager = backupRestoreManager,
            enforcementEngine = enforcementEngine
        )
    }
}
