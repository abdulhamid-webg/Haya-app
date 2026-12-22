package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.data.local.AppTimeLimitEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.FocusSessionPackageEntity
import com.example.data.local.ManagedAppEntity
import com.example.data.local.RestrictionHistoryEntity
import com.example.data.local.ScheduledRestrictionEntity
import com.example.data.local.SelfProtectionEntity
import com.example.data.repository.DeviceControlRepository
import com.example.data.repository.InstalledAppsRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.UsageAccessRepository
import com.example.domain.model.DeviceOwnerState
import com.example.domain.model.FocusSessionMode
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.RemovalCooldownState
import com.example.domain.model.SelfProtectionStatus
import com.example.domain.model.UsageAccessSummary
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Phase2UiState(
    val isLoadingApps: Boolean = true,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val deviceOwnerState: DeviceOwnerState = DeviceOwnerState(),
    val selfProtectionEntity: SelfProtectionEntity? = null,
    val usageSummary: UsageAccessSummary = UsageAccessSummary(),
    val managedApps: List<ManagedAppEntity> = emptyList(),
    val timeLimits: List<AppTimeLimitEntity> = emptyList(),
    val activeFocusSession: FocusSessionEntity? = null,
    val activeSessionPackages: List<FocusSessionPackageEntity> = emptyList(),
    val recentFocusSessions: List<FocusSessionEntity> = emptyList(),
    val schedules: List<ScheduledRestrictionEntity> = emptyList(),
    val history: List<RestrictionHistoryEntity> = emptyList(),
    val nowMillis: Long = System.currentTimeMillis(),
    val statusBanner: String? = null,
    val isWorking: Boolean = false,
    val deviceOwnerRemovalRequestedAtMillis: Long = 0L
) {
    val selfProtectionStatus: SelfProtectionStatus
        get() = when {
            !deviceOwnerState.isDeviceOwnerActive -> SelfProtectionStatus.DEVICE_OWNER_REQUIRED
            deviceOwnerState.isUninstallBlocked -> SelfProtectionStatus.PROTECTED
            else -> SelfProtectionStatus.NOT_PROTECTED
        }

    val removalCooldownState: RemovalCooldownState
        get() = RemovalCooldownState.fromRequestedAt(deviceOwnerRemovalRequestedAtMillis, nowMillis)

    val managedAppsMap: Map<String, ManagedAppEntity>
        get() = managedApps.associateBy { it.packageName }

    val timeLimitsMap: Map<String, AppTimeLimitEntity>
        get() = timeLimits.associateBy { it.packageName }

    val activeSuspendedCount: Int
        get() = managedApps.count { it.isSuspendedByHaya }

    val activeRemainingMillis: Long
        get() = activeFocusSession?.let { (it.endTimeMillis - nowMillis).coerceAtLeast(0L) } ?: 0L
}

@OptIn(ExperimentalCoroutinesApi::class)
class Phase2ViewModel(
    private val deviceControlRepository: DeviceControlRepository,
    private val installedAppsRepository: InstalledAppsRepository,
    private val usageAccessRepository: UsageAccessRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _isLoadingApps = MutableStateFlow(true)
    private val _usageSummary = MutableStateFlow(UsageAccessSummary())
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _isWorking = MutableStateFlow(false)

    private val clockTicker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1_000L)
        }
    }

    private val activeSessionPackagesFlow = deviceControlRepository.activeFocusSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else deviceControlRepository.observePackagesForSession(session.id)
        }

    val adbProvisioningCommand: String get() = deviceControlRepository.adbProvisioningCommand
    val qrProvisioningGuideJson: String get() = deviceControlRepository.qrProvisioningGuideJson

    val uiState: StateFlow<Phase2UiState> = combine(
        _isLoadingApps,
        _installedApps,
        deviceControlRepository.deviceOwnerState,
        deviceControlRepository.selfProtectionState,
        _usageSummary,
        deviceControlRepository.managedApps,
        deviceControlRepository.appTimeLimits,
        deviceControlRepository.activeFocusSession,
        activeSessionPackagesFlow,
        deviceControlRepository.recentFocusSessions,
        deviceControlRepository.scheduledRestrictions,
        deviceControlRepository.restrictionHistory,
        clockTicker,
        _statusBanner,
        _isWorking,
        preferencesRepository.preferences
    ) { v ->
        @Suppress("UNCHECKED_CAST")
        val prefs = v[15] as com.example.data.preferences.HayaUserPreferences
        Phase2UiState(
            isLoadingApps = v[0] as Boolean,
            installedApps = v[1] as List<InstalledAppInfo>,
            deviceOwnerState = v[2] as DeviceOwnerState,
            selfProtectionEntity = v[3] as SelfProtectionEntity?,
            usageSummary = v[4] as UsageAccessSummary,
            managedApps = v[5] as List<ManagedAppEntity>,
            timeLimits = v[6] as List<AppTimeLimitEntity>,
            activeFocusSession = v[7] as FocusSessionEntity?,
            activeSessionPackages = v[8] as List<FocusSessionPackageEntity>,
            recentFocusSessions = v[9] as List<FocusSessionEntity>,
            schedules = v[10] as List<ScheduledRestrictionEntity>,
            history = v[11] as List<RestrictionHistoryEntity>,
            nowMillis = v[12] as Long,
            statusBanner = v[13] as String?,
            isWorking = v[14] as Boolean,
            deviceOwnerRemovalRequestedAtMillis = prefs.deviceOwnerRemovalRequestedAtMillis
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Phase2UiState()
    )

    init {
        refreshAll()
    }

    fun refreshAll() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            runCatching { installedAppsRepository.discoverLaunchableApps() }
                .onSuccess { _installedApps.value = it }
            _isLoadingApps.value = false
        }
        viewModelScope.launch(Dispatchers.IO) {
            deviceControlRepository.refreshDeviceOwnerState()
            _usageSummary.value = usageAccessRepository.getUsageSummary()
            runCatching { deviceControlRepository.reconcile("phase2_refresh") }
        }
    }

    fun refreshDeviceOwner() {
        viewModelScope.launch(Dispatchers.IO) {
            val state = deviceControlRepository.refreshDeviceOwnerState()
            _statusBanner.value = "Device Owner status refreshed: ${state.status.name.replace('_', ' ')}"
        }
    }

    fun setSelfUninstallProtection(enabled: Boolean) {
        viewModelScope.launch {
            _isWorking.value = true
            val result = deviceControlRepository.setSelfUninstallProtection(enabled)
            _statusBanner.value = result.fold(
                onSuccess = { verified ->
                    if (verified) "Haya uninstall protection verified ACTIVE."
                    else "Haya uninstall protection disabled."
                },
                onFailure = { err -> err.message ?: "Failed to update uninstall protection." }
            )
            _isWorking.value = false
        }
    }

    fun requestDeviceOwnerRemoval() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            preferencesRepository.setDeviceOwnerRemovalRequestedAt(now)
            _statusBanner.value = "6-hour cooling-off timer started. Device Owner removal unlocks after 6 hours."
        }
    }

    fun cancelDeviceOwnerRemoval() {
        viewModelScope.launch {
            preferencesRepository.setDeviceOwnerRemovalRequestedAt(0L)
            _statusBanner.value = "Device Owner removal request cancelled."
        }
    }

    fun releaseDeviceOwner() {
        viewModelScope.launch {
            _isWorking.value = true
            val requestedAt = preferencesRepository.preferences.first().deviceOwnerRemovalRequestedAtMillis
            val result = deviceControlRepository.releaseDeviceOwner(requestedAt)
            if (result.isSuccess) {
                preferencesRepository.setDeviceOwnerRemovalRequestedAt(0L)
            }
            _statusBanner.value = result.fold(
                onSuccess = { "Device Owner privileges safely released." },
                onFailure = { err -> err.message ?: "Could not release Device Owner." }
            )
            _isWorking.value = false
        }
    }

    fun suspendSelectedApps(targets: List<Pair<String, String>>, suspend: Boolean) {
        if (targets.isEmpty()) {
            _statusBanner.value = "Select at least one application first."
            return
        }
        viewModelScope.launch {
            _isWorking.value = true
            val result = deviceControlRepository.setManualSuspension(targets, suspend)
            _statusBanner.value = buildString {
                if (result.succeededPackages.isNotEmpty()) {
                    append(if (suspend) "Suspended " else "Restored ")
                    append("${result.succeededPackages.size} app(s). ")
                }
                if (result.protectedSkippedPackages.isNotEmpty()) {
                    append("Skipped ${result.protectedSkippedPackages.size} protected app(s). ")
                }
                if (result.failedPackages.isNotEmpty()) {
                    append("Unable to modify ${result.failedPackages.size} app(s). ")
                }
                result.errorMessage?.let { append(it) }
            }.trim()
            _isWorking.value = false
        }
    }

    fun restoreAllSuspended() {
        viewModelScope.launch {
            _isWorking.value = true
            val result = deviceControlRepository.restoreAllSuspendedApps()
            _statusBanner.value = result.errorMessage
                ?: "Restored ${result.succeededPackages.size} app(s)."
            _isWorking.value = false
        }
    }

    fun saveAppTimeLimit(app: InstalledAppInfo, minutes: Int, enabled: Boolean) {
        if (minutes < 1) {
            _statusBanner.value = "Limit must be at least 1 minute."
            return
        }
        viewModelScope.launch {
            val existing = uiState.value.timeLimitsMap[app.packageName]
            deviceControlRepository.upsertTimeLimit(
                AppTimeLimitEntity(
                    packageName = app.packageName,
                    appLabel = app.label,
                    dailyLimitMinutes = minutes,
                    isEnabled = enabled,
                    todayUsageMillis = existing?.todayUsageMillis ?: 0L,
                    lastResetDateIso = existing?.lastResetDateIso ?: "",
                    isLimitSuspended = existing?.isLimitSuspended ?: false,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            _statusBanner.value = "Saved ${minutes}m daily limit for ${app.label}."
        }
    }

    fun removeAppTimeLimit(packageName: String) {
        viewModelScope.launch {
            deviceControlRepository.deleteTimeLimit(packageName)
            _statusBanner.value = "Daily limit removed."
        }
    }

    fun startFocusSession(
        name: String,
        mode: FocusSessionMode,
        durationMinutes: Int,
        apps: List<Pair<String, String>>
    ) {
        viewModelScope.launch {
            _isWorking.value = true
            val result = deviceControlRepository.startFocusSession(name, mode, durationMinutes, apps)
            _statusBanner.value = result.fold(
                onSuccess = { session ->
                    "${if (mode == FocusSessionMode.STRICT) "Strict Focus" else "Focus"} started: \"${session.name}\" (${durationMinutes}m)."
                },
                onFailure = { err -> err.message ?: "Failed to start session." }
            )
            _isWorking.value = false
        }
    }

    fun cancelActiveFocusSession() {
        viewModelScope.launch {
            val result = deviceControlRepository.cancelActiveFocusSession()
            _statusBanner.value = result.fold(
                onSuccess = { "Focus session ended and eligible apps are restoring." },
                onFailure = { err -> err.message ?: "Cannot cancel this session." }
            )
        }
    }

    fun saveSchedule(schedule: ScheduledRestrictionEntity) {
        viewModelScope.launch {
            deviceControlRepository.saveSchedule(schedule)
            _statusBanner.value = "Schedule \"${schedule.title}\" saved."
        }
    }

    fun toggleSchedule(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            deviceControlRepository.toggleScheduleEnabled(id, enabled)
        }
    }

    fun deleteSchedule(id: Long) {
        viewModelScope.launch {
            deviceControlRepository.deleteSchedule(id)
            _statusBanner.value = "Schedule deleted."
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            deviceControlRepository.clearHistory()
            _statusBanner.value = "Restriction history cleared."
        }
    }

    fun clearBanner() {
        _statusBanner.update { null }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return Phase2ViewModel(
                        deviceControlRepository = container.deviceControlRepository,
                        installedAppsRepository = container.installedAppsRepository,
                        usageAccessRepository = container.usageAccessRepository,
                        preferencesRepository = container.preferencesRepository
                    ) as T
                }
            }
    }
}
