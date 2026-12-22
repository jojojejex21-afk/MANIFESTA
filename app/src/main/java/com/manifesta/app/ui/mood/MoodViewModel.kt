package com.manifesta.app.ui.mood

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.manifesta.app.data.mood.MoodDay
import com.manifesta.app.data.mood.MoodEntry
import com.manifesta.app.data.mood.MoodRepository
import com.manifesta.app.data.mood.MoodRules
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

data class MoodState(val entries: List<MoodEntry>, val week: List<MoodDay>)

class MoodViewModel(
    private val repository: MoodRepository,
    zone: ZoneId = ZoneId.systemDefault(),
    today: Long = LocalDate.now(zone).toEpochDay()
) : ViewModel() {

    /** null = masih memuat. */
    val state: StateFlow<MoodState?> = repository.observeRecent()
        .map { entries ->
            MoodState(
                entries = entries.take(30),
                week = MoodRules.lastSevenDays(entries, today, zone)
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var selectedLevel by mutableStateOf<Int?>(null)
        private set
    var note by mutableStateOf("")
        private set

    fun select(level: Int) {
        selectedLevel = level
    }

    fun onNoteChange(value: String) {
        note = value
    }

    /** Simpan check-in; diabaikan jika belum memilih suasana hati. */
    fun save() {
        val level = selectedLevel ?: return
        val text = note.trim()
        selectedLevel = null
        note = ""
        viewModelScope.launch { repository.add(level, text) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }
}
