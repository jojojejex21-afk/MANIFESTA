package com.manifesta.app.ui.calendar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.manifesta.app.data.calendar.DayActivity
import com.manifesta.app.data.calendar.ProgressCalendarRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

class ProgressCalendarViewModel(
    repository: ProgressCalendarRepository,
    val today: Long = LocalDate.now().toEpochDay()
) : ViewModel() {

    private val currentMonth = YearMonth.from(LocalDate.ofEpochDay(today))

    /** null = masih memuat. */
    val activity: StateFlow<Map<Long, DayActivity>?> = repository.observeActivity()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var month by mutableStateOf(currentMonth)
        private set
    var selectedDay by mutableStateOf(today)
        private set

    /** Tidak bisa melihat bulan yang belum tiba. */
    val canGoNext: Boolean get() = month < currentMonth

    fun previousMonth() {
        month = month.minusMonths(1)
    }

    fun nextMonth() {
        if (canGoNext) month = month.plusMonths(1)
    }

    fun selectDay(day: Long) {
        selectedDay = day
    }

    fun goToToday() {
        month = currentMonth
        selectedDay = today
    }
}
