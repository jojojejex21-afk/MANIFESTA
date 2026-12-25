package com.manifesta.app.ui.goals

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.manifesta.app.data.goals.Goal
import com.manifesta.app.data.goals.GoalRepository
import com.manifesta.app.data.goals.Milestone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class GoalsViewModel(repository: GoalRepository) : ViewModel() {
    /** null = masih memuat. */
    val goals: StateFlow<List<Goal>?> = repository.observeGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

class GoalEditorViewModel(
    private val repository: GoalRepository,
    private var goalId: Long?,
    val today: Long = LocalDate.now().toEpochDay()
) : ViewModel() {

    var title by mutableStateOf("")
        private set
    var note by mutableStateOf("")
        private set
    var targetDay by mutableStateOf<Long?>(null)
        private set
    var isLoaded by mutableStateOf(goalId == null)
        private set

    /** Langkah yang ditulis sebelum tujuan pertama kali disimpan. */
    val drafts = mutableStateListOf<String>()

    private val observedFlow: Flow<Goal?> =
        goalId?.let { repository.observeGoal(it) } ?: flowOf(null)

    /** Tujuan yang sedang diedit (langkah dan status tercapai, langsung dari database). */
    val observed: StateFlow<Goal?> =
        observedFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private var isSaving = false

    init {
        goalId?.let { id ->
            viewModelScope.launch {
                repository.get(id)?.let {
                    title = it.title
                    note = it.note
                    targetDay = it.targetDay
                }
                isLoaded = true
            }
        }
    }

    fun onTitleChange(value: String) {
        title = value
    }

    fun onNoteChange(value: String) {
        note = value
    }

    /** [daysFromToday] null = tanpa tanggal target. */
    fun setTarget(daysFromToday: Int?) {
        targetDay = daysFromToday?.let { today + it }
    }

    fun addStep(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val id = goalId
        if (id == null) drafts.add(clean) else viewModelScope.launch { repository.addMilestone(id, clean) }
    }

    fun removeDraft(index: Int) {
        if (index in drafts.indices) drafts.removeAt(index)
    }

    fun toggleStep(milestone: Milestone) {
        viewModelScope.launch { repository.setMilestoneDone(milestone.id, !milestone.done) }
    }

    fun deleteStep(milestone: Milestone) {
        viewModelScope.launch { repository.deleteMilestone(milestone.id) }
    }

    fun toggleAchieved() {
        val id = goalId ?: return
        val achieved = observed.value?.isAchieved ?: false
        viewModelScope.launch { repository.setAchieved(id, !achieved) }
    }

    /** Simpan lalu panggil [onDone]. Tujuan tanpa judul tidak disimpan. */
    fun save(onDone: () -> Unit) {
        if (isSaving || !isLoaded || title.isBlank()) {
            onDone()
            return
        }
        isSaving = true
        viewModelScope.launch {
            val id = goalId
            if (id == null) {
                goalId = repository.add(title.trim(), note, targetDay, drafts.toList())
            } else {
                repository.update(id, title.trim(), note, targetDay)
            }
            isSaving = false
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            goalId?.let { repository.delete(it) }
            onDone()
        }
    }
}
