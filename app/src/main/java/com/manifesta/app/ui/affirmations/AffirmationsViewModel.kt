package com.manifesta.app.ui.affirmations

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.manifesta.app.data.affirmation.AffirmationRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AffirmationsViewModel(
    private val repository: AffirmationRepository
) : ViewModel() {

    val favorites: StateFlow<List<String>> = repository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Bertambah tiap kali pengguna menekan "yang lain". */
    var offset by mutableStateOf(0)
        private set

    fun next() {
        offset++
    }

    fun toggleFavorite(id: String) {
        viewModelScope.launch { repository.toggle(id) }
    }
}
