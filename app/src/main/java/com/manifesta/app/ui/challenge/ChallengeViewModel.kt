package com.manifesta.app.ui.challenge

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.manifesta.app.data.challenge.ChallengeRepository
import com.manifesta.app.data.challenge.ChallengeRules
import com.manifesta.app.data.challenge.ChallengeType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ChallengeUiState(
    val started: Boolean,
    val currentDay: Int,
    val doneDays: Set<Int>,
    val finished: Boolean
)

class ChallengeViewModel(
    private val repository: ChallengeRepository,
    private val type: ChallengeType,
    private val today: Long = LocalDate.now().toEpochDay()
) : ViewModel() {

    /** null = masih memuat. */
    val state: StateFlow<ChallengeUiState?> = repository.observeProgress(type)
        .map { progress ->
            val start = progress.startDay
            ChallengeUiState(
                started = start != null,
                currentDay = if (start == null) 0 else ChallengeRules.currentDay(start, today, type.length),
                doneDays = progress.doneDays,
                finished = start != null && ChallengeRules.isFinished(progress.doneDays, type.length)
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun start() {
        viewModelScope.launch { repository.start(type, today) }
    }

    fun setDayDone(day: Int, done: Boolean) {
        viewModelScope.launch { repository.setDayDone(type, day, done, today) }
    }

    fun reset() {
        viewModelScope.launch { repository.reset(type) }
    }
}
