package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.data.preferences.HayaUserPreferences
import com.example.data.preferences.ThemeMode
import com.example.data.repository.DeviceControlRepository
import com.example.data.repository.InstalledAppsRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ShizukuRepository
import com.example.data.repository.UsageAccessRepository
import com.example.domain.model.DeviceOwnerState
import com.example.domain.model.ShizukuState
import com.example.domain.model.UsageAccessSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AppGateState {
    data object Loading : AppGateState
    data object OnboardingRequired : AppGateState
    data object ReconnectRequired : AppGateState
    data object Ready : AppGateState
}

data class MainUiState(
    val preferencesLoaded: Boolean = false,
    val preferences: HayaUserPreferences = HayaUserPreferences(),
    val shizukuState: ShizukuState = ShizukuState(),
    val deviceOwnerState: DeviceOwnerState = DeviceOwnerState(),
    val usageSummary: UsageAccessSummary = UsageAccessSummary(),
    val discoveredAppsCount: Int = 0,
    val selectedAppsCount: Int = 0,
    val actionMessage: String? = null
) {
    /**
     * If Haya holds legitimate Android Device Owner privileges, Shizuku is NOT required:
     * Haya unlocks directly to Ready. Shizuku remains available as an optional integration.
     */
    val gateState: AppGateState
        get() = when {
            !preferencesLoaded -> AppGateState.Loading
            deviceOwnerState.isDeviceOwnerActive -> AppGateState.Ready
            !preferences.onboardingCompleted -> AppGateState.OnboardingRequired
            !shizukuState.isReady -> AppGateState.ReconnectRequired
            else -> AppGateState.Ready
        }
}

class MainViewModel(
    private val shizukuRepository: ShizukuRepository,
    private val deviceControlRepository: DeviceControlRepository,
    private val usageAccessRepository: UsageAccessRepository,
    private val installedAppsRepository: InstalledAppsRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _preferencesLoaded = MutableStateFlow(false)
    private val _usageSummary = MutableStateFlow(UsageAccessSummary())
    private val _discoveredAppsCount = MutableStateFlow(0)
    private val _actionMessage = MutableStateFlow<String?>(null)

    private val preferencesFlow = preferencesRepository.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HayaUserPreferences()
    )

    val uiState: StateFlow<MainUiState> = combine(
        _preferencesLoaded,
        preferencesFlow,
        shizukuRepository.state,
        deviceControlRepository.deviceOwnerState,
        _usageSummary,
        installedAppsRepository.selectedCount,
        _discoveredAppsCount,
        _actionMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        MainUiState(
            preferencesLoaded = values[0] as Boolean,
            preferences = values[1] as HayaUserPreferences,
            shizukuState = values[2] as ShizukuState,
            deviceOwnerState = values[3] as DeviceOwnerState,
            usageSummary = values[4] as UsageAccessSummary,
            selectedAppsCount = values[5] as Int,
            discoveredAppsCount = values[6] as Int,
            actionMessage = values[7] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect {
                if (!_preferencesLoaded.value) {
                    _preferencesLoaded.value = true
                }
            }
        }
        refreshAllStatuses()
    }

    fun refreshAllStatuses() {
        deviceControlRepository.refreshDeviceOwnerState()
        shizukuRepository.refreshStatus()
        refreshUsageAccess()
        refreshAppCount()
    }

    fun refreshShizukuStatus() {
        shizukuRepository.refreshStatus()
        if (shizukuRepository.state.value.isReady) {
            viewModelScope.launch {
                preferencesRepository.setLastShizukuVerified(System.currentTimeMillis())
            }
        }
    }

    fun refreshUsageAccess() {
        viewModelScope.launch(Dispatchers.IO) {
            _usageSummary.value = usageAccessRepository.getUsageSummary()
        }
    }

    private fun refreshAppCount() {
        viewModelScope.launch {
            val apps = installedAppsRepository.discoverLaunchableApps()
            _discoveredAppsCount.value = apps.size
        }
    }

    fun requestShizukuAuthorization() {
        val result = shizukuRepository.requestPermission()
        result.onFailure { err ->
            _actionMessage.value = err.message ?: "Unable to request Shizuku permission."
        }
    }

    fun openShizukuApp() {
        if (!shizukuRepository.openShizukuApp()) {
            _actionMessage.value = "Shizuku Manager could not be opened. Verify it is installed."
        }
    }

    fun openShizukuWebsite() {
        if (!shizukuRepository.openShizukuWebsite()) {
            _actionMessage.value = "No browser found to open https://shizuku.rikka.app/"
        }
    }

    fun openDeveloperOptions() {
        if (!shizukuRepository.openDeveloperOptions()) {
            _actionMessage.value = "Unable to open Android Developer Options."
        }
    }

    fun openUsageAccessSettings() {
        viewModelScope.launch {
            preferencesRepository.setUsageAccessPrompted(true)
        }
        if (!usageAccessRepository.openUsageAccessSettings()) {
            _actionMessage.value = "Unable to open Android Usage Access settings."
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun clearMessage() {
        _actionMessage.update { null }
    }

    fun resetOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(false)
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(
                        shizukuRepository = container.shizukuRepository,
                        deviceControlRepository = container.deviceControlRepository,
                        usageAccessRepository = container.usageAccessRepository,
                        installedAppsRepository = container.installedAppsRepository,
                        preferencesRepository = container.preferencesRepository
                    ) as T
                }
            }
    }
}
