package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.data.repository.InstalledAppsRepository
import com.example.domain.model.InstalledAppInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppFilterMode {
    ALL,
    USER,
    SYSTEM,
    SELECTED
}

data class AppsUiState(
    val isLoading: Boolean = true,
    val allApps: List<InstalledAppInfo> = emptyList(),
    val selectedPackages: Set<String> = emptySet(),
    val searchQuery: String = "",
    val filterMode: AppFilterMode = AppFilterMode.ALL,
    val errorMessage: String? = null
) {
    val filteredApps: List<InstalledAppInfo>
        get() {
            val q = searchQuery.trim().lowercase()
            return allApps.filter { app ->
                val matchesFilter = when (filterMode) {
                    AppFilterMode.ALL -> true
                    AppFilterMode.USER -> !app.isSystemApp
                    AppFilterMode.SYSTEM -> app.isSystemApp
                    AppFilterMode.SELECTED -> app.packageName in selectedPackages
                }
                val matchesQuery = q.isEmpty() ||
                    app.label.lowercase().contains(q) ||
                    app.packageName.lowercase().contains(q)
                matchesFilter && matchesQuery
            }
        }
}

class AppsViewModel(
    private val installedAppsRepository: InstalledAppsRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(true)
    private val _allApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _searchQuery = MutableStateFlow("")
    private val _filterMode = MutableStateFlow(AppFilterMode.ALL)
    private val _errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AppsUiState> = combine(
        _isLoading,
        _allApps,
        installedAppsRepository.selectedPackages,
        _searchQuery,
        _filterMode,
        _errorMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        AppsUiState(
            isLoading = values[0] as Boolean,
            allApps = values[1] as List<InstalledAppInfo>,
            selectedPackages = (values[2] as List<String>).toSet(),
            searchQuery = values[3] as String,
            filterMode = values[4] as AppFilterMode,
            errorMessage = values[5] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppsUiState()
    )

    init {
        refreshApps()
    }

    fun refreshApps() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            runCatching { installedAppsRepository.discoverLaunchableApps() }
                .onSuccess { apps ->
                    _allApps.value = apps
                }
                .onFailure { err ->
                    _errorMessage.value = err.localizedMessage ?: "Failed to load installed applications."
                }
            _isLoading.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterMode(mode: AppFilterMode) {
        _filterMode.value = mode
    }

    fun toggleAppSelection(app: InstalledAppInfo) {
        val isSelected = app.packageName in uiState.value.selectedPackages
        viewModelScope.launch {
            installedAppsRepository.toggleSelection(app, isSelected)
        }
    }

    fun selectAllVisible() {
        val currentMap = _allApps.value.associateBy { it.packageName }
        val newPackages = uiState.value.selectedPackages + uiState.value.filteredApps.map { it.packageName }
        val selectedList = newPackages.mapNotNull { currentMap[it] }
        viewModelScope.launch {
            installedAppsRepository.replaceSelection(selectedList)
        }
    }

    fun clearAllSelections() {
        viewModelScope.launch {
            installedAppsRepository.replaceSelection(emptyList())
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AppsViewModel(
                        installedAppsRepository = container.installedAppsRepository
                    ) as T
                }
            }
    }
}
