package com.manifesta.app.ui.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.manifesta.app.data.habits.Habit
import com.manifesta.app.data.habits.HabitRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class HabitsViewModel(
    private val repository: HabitRepository,
    val today: Long = LocalDate.now().toEpochDay()
) : ViewModel() {

    /** null = masih memuat. */
    val habits: StateFlow<List<Habit>?> = repository.observeHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun add(name: String) {
        viewModelScope.launch { repository.add(name) }
    }

    fun rename(id: Long, name: String) {
        viewModelScope.launch { repository.rename(id, name) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    fun setDone(habitId: Long, day: Long, done: Boolean) {
        viewModelScope.launch { repository.setDone(habitId, day, done) }
    }
}
