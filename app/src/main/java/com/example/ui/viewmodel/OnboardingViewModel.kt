package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ShizukuRepository
import com.example.domain.model.ShizukuState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val currentStep: Int = 1,
    val totalSteps: Int = 9,
    val shizukuState: ShizukuState = ShizukuState(),
    val userFeedback: String? = null
) {
    val canProceedFromCurrentStep: Boolean
        get() = when (currentStep) {
            1, 2 -> true
            3 -> true // Advances to Install guide (Step 4) if missing, or skips to Start guide (Step 5) if installed
            4 -> shizukuState.isInstalled
            5 -> true
            6 -> shizukuState.isBinderAlive
            7 -> shizukuState.isPermissionGranted
            8 -> shizukuState.isReady
            9 -> shizukuState.isReady
            else -> false
        }
}

class OnboardingViewModel(
    private val shizukuRepository: ShizukuRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _currentStep = MutableStateFlow(1)
    private val _userFeedback = MutableStateFlow<String?>(null)

    val uiState: StateFlow<OnboardingUiState> = combine(
        _currentStep,
        shizukuRepository.state,
        _userFeedback
    ) { step, shizuku, feedback ->
        OnboardingUiState(
            currentStep = step,
            shizukuState = shizuku,
            userFeedback = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = OnboardingUiState()
    )

    fun refreshShizuku() {
        _userFeedback.value = null
        shizukuRepository.refreshStatus()
    }

    fun nextStep() {
        _userFeedback.value = null
        val step = _currentStep.value
        val shizuku = shizukuRepository.state.value

        val target = when (step) {
            1 -> 2
            2 -> {
                shizukuRepository.refreshStatus()
                3
            }
            3 -> {
                shizukuRepository.refreshStatus()
                if (shizukuRepository.state.value.isInstalled) 5 else 4
            }
            4 -> {
                shizukuRepository.refreshStatus()
                if (shizukuRepository.state.value.isInstalled) 5 else {
                    _userFeedback.value = "Shizuku is still not detected. Install it from shizuku.rikka.app and check again."
                    4
                }
            }
            5 -> {
                shizukuRepository.refreshStatus()
                6
            }
            6 -> {
                shizukuRepository.refreshStatus()
                if (shizukuRepository.state.value.isBinderAlive) 7 else {
                    _userFeedback.value = "Shizuku service is not running yet. Start it in the Shizuku app and re-check."
                    6
                }
            }
            7 -> {
                shizukuRepository.refreshStatus()
                if (shizukuRepository.state.value.isPermissionGranted) 8 else {
                    _userFeedback.value = "Grant Shizuku authorization to continue to connection verification."
                    7
                }
            }
            8 -> {
                shizukuRepository.refreshStatus()
                if (shizukuRepository.state.value.isReady) 9 else {
                    _userFeedback.value = "Connection could not be verified. Ensure Shizuku is running and authorized."
                    8
                }
            }
            else -> step
        }

        _currentStep.value = target
    }

    fun previousStep() {
        _userFeedback.value = null
        val step = _currentStep.value
        val shizuku = shizukuRepository.state.value
        val target = when {
            step == 5 && shizuku.isInstalled -> 3
            step > 1 -> step - 1
            else -> 1
        }
        _currentStep.value = target
    }

    fun requestShizukuPermission() {
        _userFeedback.value = null
        val result = shizukuRepository.requestPermission()
        result.onFailure { err ->
            _userFeedback.value = err.message ?: "Could not open Shizuku authorization prompt."
        }
    }

    fun openShizukuWebsite() {
        if (!shizukuRepository.openShizukuWebsite()) {
            _userFeedback.value = "Unable to open browser. Visit https://shizuku.rikka.app/ manually."
        }
    }

    fun openShizukuApp() {
        if (!shizukuRepository.openShizukuApp()) {
            _userFeedback.value = "Shizuku app could not be launched. Ensure it is installed."
        }
    }

    fun openDeveloperOptions() {
        if (!shizukuRepository.openDeveloperOptions()) {
            _userFeedback.value = "Unable to open Developer Options on this device."
        }
    }

    fun completeOnboarding(onCompleted: () -> Unit) {
        shizukuRepository.refreshStatus()
        if (!shizukuRepository.state.value.isReady) {
            _userFeedback.value = "Shizuku must remain connected and authorized to enter the dashboard."
            _currentStep.value = 8
            return
        }
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
            onCompleted()
        }
    }

    fun clearFeedback() {
        _userFeedback.update { null }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return OnboardingViewModel(
                        shizukuRepository = container.shizukuRepository,
                        preferencesRepository = container.preferencesRepository
                    ) as T
                }
            }
    }
}
