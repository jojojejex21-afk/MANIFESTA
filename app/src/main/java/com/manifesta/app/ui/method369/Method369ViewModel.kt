package com.manifesta.app.ui.method369

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.manifesta.app.data.method369.DayEntry
import com.manifesta.app.data.method369.Method369Repository
import com.manifesta.app.data.method369.Method369Rules
import com.manifesta.app.data.method369.Method369Slot
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class Method369State(
    val morning: Int,
    val afternoon: Int,
    val evening: Int,
    val streak: Int,
    val week: List<DayEntry>
) {
    fun count(slot: Method369Slot): Int = when (slot) {
        Method369Slot.MORNING -> morning
        Method369Slot.AFTERNOON -> afternoon
        Method369Slot.EVENING -> evening
    }
}

class Method369ViewModel(
    private val repository: Method369Repository,
    private val today: Long = LocalDate.now().toEpochDay()
) : ViewModel() {

    /** null = masih memuat. */
    val state: StateFlow<Method369State?> = repository.observeLogs()
        .map { logs ->
            val todayLog = logs.firstOrNull { it.dayEpoch == today }
            Method369State(
                morning = todayLog?.morning ?: 0,
                afternoon = todayLog?.afternoon ?: 0,
                evening = todayLog?.evening ?: 0,
                streak = Method369Rules.currentStreak(logs, today),
                week = Method369Rules.lastSevenDays(logs, today)
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var intention by mutableStateOf("")
        private set

    private var intentionJob: Job? = null

    init {
        viewModelScope.launch {
            val logs = repository.observeLogs().first()
            val source = logs.firstOrNull { it.dayEpoch == today } ?: logs.firstOrNull()
            // Jangan menimpa ketikan pengguna jika ia sudah mulai mengetik.
            if (intention.isEmpty()) intention = source?.intention.orEmpty()
        }
    }

    fun onIntentionChange(value: String) {
        intention = value
        intentionJob?.cancel()
        intentionJob = viewModelScope.launch { repository.setIntention(today, value) }
    }

    fun adjust(slot: Method369Slot, delta: Int) {
        viewModelScope.launch { repository.adjust(today, slot, delta) }
    }
}
