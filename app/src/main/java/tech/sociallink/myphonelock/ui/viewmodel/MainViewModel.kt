package tech.sociallink.myphonelock.ui.viewmodel

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import tech.sociallink.myphonelock.data.local.UserPreferencesRepository
import tech.sociallink.myphonelock.data.model.FocusSession
import tech.sociallink.myphonelock.data.model.LockMode
import tech.sociallink.myphonelock.data.repository.SessionRepository
import tech.sociallink.myphonelock.dpc.DevicePolicyHelper
import tech.sociallink.myphonelock.dpc.LockTaskFeaturesConfig
import tech.sociallink.myphonelock.engine.SessionEngine
import tech.sociallink.myphonelock.util.UsageAccessHelper
import java.util.Locale

class MainViewModel(
    private val sessionEngine: SessionEngine,
    private val sessionRepository: SessionRepository,
    private val devicePolicyHelper: DevicePolicyHelper,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val activeSession: StateFlow<FocusSession?> = sessionRepository.activeSessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _isDeviceOwner = MutableStateFlow(devicePolicyHelper.isDeviceOwner())
    val isDeviceOwner: StateFlow<Boolean> = _isDeviceOwner.asStateFlow()

    private val _hasUsageAccess = MutableStateFlow(false)
    val hasUsageAccess: StateFlow<Boolean> = _hasUsageAccess.asStateFlow()

    private val _selectedLockMode = MutableStateFlow(LockMode.SOFT_LOCK)
    val selectedLockMode: StateFlow<LockMode> = _selectedLockMode.asStateFlow()

    private val _selectedDurationMinutes = MutableStateFlow(25)
    val selectedDurationMinutes: StateFlow<Int> = _selectedDurationMinutes.asStateFlow()

    private val _selectedPackages = MutableStateFlow<List<String>>(emptyList())
    val selectedPackages: StateFlow<List<String>> = _selectedPackages.asStateFlow()

    private val _remainingTimeFormatted = MutableStateFlow("00:00")
    val remainingTimeFormatted: StateFlow<String> = _remainingTimeFormatted.asStateFlow()

    private val _sessionProgress = MutableStateFlow(0f)
    val sessionProgress: StateFlow<Float> = _sessionProgress.asStateFlow()

    private var countdownJob: Job? = null

    init {
        checkDeviceOwnerStatus()
        loadPreferences()
        observeActiveSession()
    }

    fun checkDeviceOwnerStatus() {
        _isDeviceOwner.value = devicePolicyHelper.isDeviceOwner()
    }

    fun checkUsageAccess(context: Context) {
        _hasUsageAccess.value = UsageAccessHelper.hasUsageAccess(context)
    }

    private fun loadPreferences() {
        viewModelScope.launch {
            _selectedDurationMinutes.value = preferencesRepository.defaultDurationMinutes.first()
            _selectedLockMode.value = preferencesRepository.selectedLockMode.first()
        }
    }

    private fun observeActiveSession() {
        viewModelScope.launch {
            activeSession.collect { session ->
                if (session != null && !session.isExpired) {
                    startCountdownTicker(session)
                } else {
                    stopCountdownTicker()
                }
            }
        }
    }

    private fun startCountdownTicker(session: FocusSession) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (isActive) {
                val remaining = session.expiryTimestamp - System.currentTimeMillis()
                if (remaining <= 0) {
                    _remainingTimeFormatted.value = "00:00"
                    _sessionProgress.value = 1f
                    break
                }
                _remainingTimeFormatted.value = formatMillis(remaining)
                _sessionProgress.value = session.progress
                delay(1000L)
            }
        }
    }

    private fun stopCountdownTicker() {
        countdownJob?.cancel()
        countdownJob = null
        _remainingTimeFormatted.value = "00:00"
        _sessionProgress.value = 0f
    }

    fun setSelectedDuration(minutes: Int) {
        _selectedDurationMinutes.value = minutes
    }

    fun setSelectedPackages(packages: List<String>) {
        _selectedPackages.value = packages
    }

    fun setSelectedLockMode(mode: LockMode) {
        _selectedLockMode.value = mode
        viewModelScope.launch {
            preferencesRepository.setSelectedLockMode(mode)
        }
    }

    suspend fun startSession(activity: Activity): Result<FocusSession> {
        val features = LockTaskFeaturesConfig(
            enableSystemInfo = preferencesRepository.isSystemInfoAllowed.first(),
            enableNotifications = preferencesRepository.isNotificationsAllowed.first(),
            enableGlobalActions = preferencesRepository.isGlobalActionsAllowed.first()
        )

        val result = sessionEngine.startSession(
            activity = activity,
            durationMinutes = _selectedDurationMinutes.value,
            requestedPackages = _selectedPackages.value,
            featuresConfig = features,
            lockMode = _selectedLockMode.value
        )
        return result
    }

    suspend fun endSession(activity: Activity? = null): Result<Unit> {
        val current = activeSession.value ?: return Result.success(Unit)
        return sessionEngine.endSession(current.id, activity)
    }

    fun reconcile(activity: Activity) {
        viewModelScope.launch {
            sessionEngine.reconcileSession(activity)
            checkDeviceOwnerStatus()
            checkUsageAccess(activity)
        }
    }

    private fun formatMillis(millis: Long): String {
        val totalSecs = (millis / 1000).coerceAtLeast(0)
        val hours = totalSecs / 3600
        val minutes = (totalSecs % 3600) / 60
        val seconds = totalSecs % 60
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }

    class Factory(
        private val sessionEngine: SessionEngine,
        private val sessionRepository: SessionRepository,
        private val devicePolicyHelper: DevicePolicyHelper,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                sessionEngine,
                sessionRepository,
                devicePolicyHelper,
                preferencesRepository
            ) as T
        }
    }
}
