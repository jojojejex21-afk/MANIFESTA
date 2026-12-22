package com.manifesta.app.ui.learning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.manifesta.app.data.learning.LessonProgressStore
import com.manifesta.app.data.learning.LessonRules
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class AcademyViewModel(private val store: LessonProgressStore) : ViewModel() {
    val completed: StateFlow<Set<String>> = store.completed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun setCompleted(index: Int, done: Boolean) {
        store.setCompleted(LessonRules.academyId(index), done)
    }
}
