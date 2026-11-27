package tech.sociallink.myphonelock.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tech.sociallink.myphonelock.data.model.FocusSession
import tech.sociallink.myphonelock.data.model.SessionStatus
import tech.sociallink.myphonelock.data.repository.SessionRepository

data class FocusStats(
    val totalSessions: Int = 0,
    val completedSessions: Int = 0,
    val totalFocusHours: Double = 0.0,
    val completionRatePercentage: Int = 0
)

class StatsViewModel(
    private val sessionRepository: SessionRepository
) : ViewModel() {

    val allSessions: StateFlow<List<FocusSession>> = sessionRepository.allSessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats: StateFlow<FocusStats> = allSessions.map { list ->
        val total = list.size
        val completed = list.count { it.status == SessionStatus.COMPLETED }
        val totalMinutes = list.filter { it.status == SessionStatus.COMPLETED }.sumOf { it.durationMinutes }
        val totalHours = String.format("%.1f", totalMinutes / 60.0).toDoubleOrNull() ?: 0.0
        val rate = if (total > 0) ((completed.toDouble() / total.toDouble()) * 100).toInt() else 0

        FocusStats(
            totalSessions = total,
            completedSessions = completed,
            totalFocusHours = totalHours,
            completionRatePercentage = rate
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FocusStats())

    fun clearHistory() {
        viewModelScope.launch {
            sessionRepository.clearHistory()
        }
    }

    class Factory(
        private val sessionRepository: SessionRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StatsViewModel(sessionRepository) as T
        }
    }
}

