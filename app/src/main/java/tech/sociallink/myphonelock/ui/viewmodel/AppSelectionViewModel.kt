package tech.sociallink.myphonelock.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tech.sociallink.myphonelock.data.local.UserPreferencesRepository
import tech.sociallink.myphonelock.data.model.AppCategory
import tech.sociallink.myphonelock.data.model.AppInfo
import tech.sociallink.myphonelock.discovery.AppDiscoveryRepository

enum class AppFilterType {
    ALL,
    ESSENTIAL,
    USER,
    SYSTEM
}

class AppSelectionViewModel(
    private val discoveryRepository: AppDiscoveryRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _allApps = MutableStateFlow<List<AppInfo>>(emptyList())
    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterType = MutableStateFlow(AppFilterType.ALL)
    val filterType: StateFlow<AppFilterType> = _filterType.asStateFlow()

    private val _selectedPackages = MutableStateFlow<Set<String>>(emptySet())
    val selectedPackages: StateFlow<Set<String>> = _selectedPackages.asStateFlow()

    val filteredApps: StateFlow<List<AppInfo>> = combine(
        _allApps,
        _searchQuery,
        _filterType,
        _selectedPackages
    ) { apps, query, filter, selected ->
        apps.filter { app ->
            val matchesQuery = query.isBlank() ||
                    app.appName.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                AppFilterType.ALL -> true
                AppFilterType.ESSENTIAL -> app.category != AppCategory.OTHER
                AppFilterType.USER -> !app.isSystemApp
                AppFilterType.SYSTEM -> app.isSystemApp
            }

            matchesQuery && matchesFilter
        }.map { app ->
            app.copy(isSelected = selected.contains(app.packageName))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadApps()
    }

    fun loadApps() {
        viewModelScope.launch {
            _isLoading.value = true
            val apps = discoveryRepository.getInstalledApplications()
            _allApps.value = apps

            // Load saved default packages if present, otherwise select essential apps by default
            val savedPackages = preferencesRepository.defaultAllowedPackages.first()
            if (savedPackages.isNotEmpty()) {
                _selectedPackages.value = savedPackages
            } else {
                val essentialPackages = apps.filter { it.category != AppCategory.OTHER }.map { it.packageName }.toSet()
                _selectedPackages.value = essentialPackages
            }
            _isLoading.value = false
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onFilterTypeChanged(type: AppFilterType) {
        _filterType.value = type
    }

    fun togglePackage(packageName: String) {
        val current = _selectedPackages.value.toMutableSet()
        if (current.contains(packageName)) {
            current.remove(packageName)
        } else {
            current.add(packageName)
        }
        _selectedPackages.value = current
    }

    fun selectEssentialOnly() {
        val essentialPackages = _allApps.value
            .filter { it.category != AppCategory.OTHER }
            .map { it.packageName }
            .toSet()
        _selectedPackages.value = essentialPackages
    }

    fun selectAll() {
        _selectedPackages.value = _allApps.value.map { it.packageName }.toSet()
    }

    fun clearAll() {
        _selectedPackages.value = emptySet()
    }

    fun saveAsDefault() {
        viewModelScope.launch {
            preferencesRepository.setDefaultAllowedPackages(_selectedPackages.value)
        }
    }

    class Factory(
        private val discoveryRepository: AppDiscoveryRepository,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppSelectionViewModel(discoveryRepository, preferencesRepository) as T
        }
    }
}

