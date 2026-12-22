package com.example.data.repository

import com.example.data.local.AppTimeLimitDao
import com.example.data.local.AppTimeLimitEntity
import com.example.data.local.FocusSessionDao
import com.example.data.local.FocusSessionEntity
import com.example.data.local.FocusSessionPackageEntity
import com.example.data.local.ManagedAppDao
import com.example.data.local.ManagedAppEntity
import com.example.data.local.RestrictionHistoryDao
import com.example.data.local.RestrictionHistoryEntity
import com.example.data.local.ScheduledRestrictionDao
import com.example.data.local.ScheduledRestrictionEntity
import com.example.data.local.SelfProtectionDao
import com.example.data.local.SelfProtectionEntity
import com.example.domain.model.DeviceOwnerState
import com.example.domain.model.FocusSessionMode
import com.example.domain.model.SuspensionResult
import com.example.integration.deviceowner.DeviceOwnerManager
import com.example.integration.enforcement.EnforcementEngine
import com.example.integration.enforcement.EnforcementScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class DeviceControlRepository(
    private val deviceOwnerManager: DeviceOwnerManager,
    private val enforcementEngine: EnforcementEngine,
    private val scheduler: EnforcementScheduler,
    private val managedAppDao: ManagedAppDao,
    private val appTimeLimitDao: AppTimeLimitDao,
    private val focusSessionDao: FocusSessionDao,
    private val scheduledRestrictionDao: ScheduledRestrictionDao,
    private val restrictionHistoryDao: RestrictionHistoryDao,
    private val selfProtectionDao: SelfProtectionDao
) {
    val deviceOwnerState: StateFlow<DeviceOwnerState> = deviceOwnerManager.state
    val managedApps: Flow<List<ManagedAppEntity>> = managedAppDao.observeAll()
    val appTimeLimits: Flow<List<AppTimeLimitEntity>> = appTimeLimitDao.observeAll()
    val activeFocusSession: Flow<FocusSessionEntity?> = focusSessionDao.observeActiveSession()
    val recentFocusSessions: Flow<List<FocusSessionEntity>> = focusSessionDao.observeRecentSessions()
    val scheduledRestrictions: Flow<List<ScheduledRestrictionEntity>> = scheduledRestrictionDao.observeAll()
    val restrictionHistory: Flow<List<RestrictionHistoryEntity>> = restrictionHistoryDao.observeRecent()
    val selfProtectionState: Flow<SelfProtectionEntity?> = selfProtectionDao.observe()

    val adbProvisioningCommand: String get() = deviceOwnerManager.adbProvisioningCommand
    val qrProvisioningGuideJson: String get() = deviceOwnerManager.qrProvisioningGuideJson

    fun observePackagesForSession(sessionId: Long): Flow<List<FocusSessionPackageEntity>> =
        focusSessionDao.observePackagesForSession(sessionId)

    fun refreshDeviceOwnerState(): DeviceOwnerState = deviceOwnerManager.refreshState()

    suspend fun reconcile(reason: String = "ui_refresh") = enforcementEngine.reconcile(reason)

    suspend fun setSelfUninstallProtection(enabled: Boolean): Result<Boolean> =
        enforcementEngine.setSelfUninstallProtection(enabled)

    suspend fun releaseDeviceOwner(requestedAtMillis: Long): Result<Unit> {
        val now = System.currentTimeMillis()
        val cooldown = com.example.domain.model.RemovalCooldownState.fromRequestedAt(requestedAtMillis, now)
        if (!cooldown.isRequested) {
            return Result.failure(
                IllegalStateException("Start the 6-hour waiting period before removing Device Owner privilege.")
            )
        }
        if (!cooldown.isUnlocked) {
            val minsLeft = (cooldown.remainingMillis / 60_000L).coerceAtLeast(1L)
            return Result.failure(
                IllegalStateException("6-hour cooling-off period active. Wait ${minsLeft}m more or cancel the request.")
            )
        }
        val result = deviceOwnerManager.releaseDeviceOwner()
        enforcementEngine.logEvent(
            category = com.example.domain.model.EnforcementEventCategory.DEVICE_OWNER,
            action = "Release Device Owner",
            succeeded = result.isSuccess,
            details = result.exceptionOrNull()?.localizedMessage
                ?: "Owner released Device Owner privileges safely after 6-hour cooling-off period."
        )
        return result
    }

    suspend fun setManualSuspension(targets: List<Pair<String, String>>, suspend: Boolean): SuspensionResult =
        enforcementEngine.setManualSuspension(targets, suspend)

    suspend fun restoreAllSuspendedApps(): SuspensionResult =
        enforcementEngine.restoreAllSuspendedApps()

    suspend fun upsertTimeLimit(limit: AppTimeLimitEntity) {
        appTimeLimitDao.upsert(limit)
        enforcementEngine.reconcile("limit_updated")
    }

    suspend fun deleteTimeLimit(packageName: String) {
        appTimeLimitDao.deleteByPackage(packageName)
        enforcementEngine.reconcile("limit_deleted")
    }

    suspend fun startFocusSession(
        name: String,
        mode: FocusSessionMode,
        durationMinutes: Int,
        selectedApps: List<Pair<String, String>>
    ): Result<FocusSessionEntity> =
        enforcementEngine.startFocusSession(name, mode, durationMinutes, selectedApps)

    suspend fun cancelActiveFocusSession(): Result<Unit> =
        enforcementEngine.cancelActiveFocusSession()

    suspend fun saveSchedule(schedule: ScheduledRestrictionEntity) {
        scheduledRestrictionDao.upsert(schedule)
        scheduler.scheduleNextReconcilePulse()
        enforcementEngine.reconcile("schedule_saved")
    }

    suspend fun toggleScheduleEnabled(id: Long, enabled: Boolean) {
        scheduledRestrictionDao.setEnabled(id, enabled, System.currentTimeMillis())
        enforcementEngine.reconcile("schedule_toggled")
    }

    suspend fun deleteSchedule(id: Long) {
        scheduledRestrictionDao.deleteById(id)
        enforcementEngine.reconcile("schedule_deleted")
    }

    suspend fun clearHistory() {
        restrictionHistoryDao.clearAll()
    }
}
