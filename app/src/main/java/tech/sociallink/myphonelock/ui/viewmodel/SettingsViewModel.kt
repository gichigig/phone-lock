package tech.sociallink.myphonelock.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tech.sociallink.myphonelock.data.local.UserPreferencesRepository

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val systemInfoAllowed: StateFlow<Boolean> = preferencesRepository.isSystemInfoAllowed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val notificationsAllowed: StateFlow<Boolean> = preferencesRepository.isNotificationsAllowed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val globalActionsAllowed: StateFlow<Boolean> = preferencesRepository.isGlobalActionsAllowed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val defaultDuration: StateFlow<Int> = preferencesRepository.defaultDurationMinutes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 25)

    fun setSystemInfoAllowed(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSystemInfoAllowed(enabled)
        }
    }

    fun setNotificationsAllowed(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationsAllowed(enabled)
        }
    }

    fun setGlobalActionsAllowed(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setGlobalActionsAllowed(enabled)
        }
    }

    fun setDefaultDuration(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setDefaultDuration(minutes)
        }
    }

    class Factory(
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(preferencesRepository) as T
        }
    }
}

