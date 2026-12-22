package com.manifesta.app.ui.ritual

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.manifesta.app.data.ritual.RitualPeriod
import com.manifesta.app.data.ritual.RitualRepository
import com.manifesta.app.data.ritual.RitualRules
import com.manifesta.app.data.ritual.RitualStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

class RitualViewModel(
    private val repository: RitualRepository,
    private val today: Long = LocalDate.now().toEpochDay(),
    initialPeriod: RitualPeriod = RitualRules.periodForHour(LocalTime.now().hour)
) : ViewModel() {

    private val _period = MutableStateFlow(initialPeriod)
    val period: StateFlow<RitualPeriod> = _period.asStateFlow()

    /** Langkah untuk periode terpilih. null = masih memuat. */
    val steps: StateFlow<List<RitualStep>?> =
        combine(repository.observeDay(today), _period) { all, period ->
            all.filter { it.period == period }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectPeriod(period: RitualPeriod) {
        _period.value = period
    }

    fun addStep(text: String) {
        val period = _period.value
        viewModelScope.launch { repository.addStep(period, text) }
    }

    fun addSuggestions(texts: List<String>) {
        val period = _period.value
        viewModelScope.launch { repository.addSteps(period, texts) }
    }

    fun deleteStep(id: Long) {
        viewModelScope.launch { repository.deleteStep(id) }
    }

    fun setDone(stepId: Long, done: Boolean) {
        viewModelScope.launch { repository.setDone(stepId, today, done) }
    }
}
