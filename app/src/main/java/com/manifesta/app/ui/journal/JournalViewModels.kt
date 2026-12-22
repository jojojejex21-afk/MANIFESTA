package com.manifesta.app.ui.journal

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.manifesta.app.data.journal.JournalEntry
import com.manifesta.app.data.journal.JournalRepository
import com.manifesta.app.data.journal.JournalType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class JournalListViewModel(
    repository: JournalRepository,
    type: JournalType
) : ViewModel() {
    /** null = masih memuat, list kosong = belum ada entri. */
    val entries: StateFlow<List<JournalEntry>?> = repository.observe(type)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

class JournalEditorViewModel(
    private val repository: JournalRepository,
    private val type: JournalType,
    private var entryId: Long?
) : ViewModel() {

    var title by mutableStateOf("")
        private set
    var body by mutableStateOf("")
        private set
    var isLoaded by mutableStateOf(entryId == null)
        private set

    private var isSaving = false

    init {
        entryId?.let { id ->
            viewModelScope.launch {
                repository.get(id)?.let {
                    title = it.title
                    body = it.body
                }
                isLoaded = true
            }
        }
    }

    fun onTitleChange(value: String) {
        title = value
    }

    fun onBodyChange(value: String) {
        body = value
    }

    /** Simpan lalu panggil [onDone]. Entri baru yang kosong tidak disimpan. */
    fun save(onDone: () -> Unit) {
        if (isSaving || !isLoaded) {
            onDone()
            return
        }
        isSaving = true
        viewModelScope.launch {
            val id = entryId
            if (id != null) {
                repository.update(id, title.trim(), body)
            } else if (title.isNotBlank() || body.isNotBlank()) {
                entryId = repository.add(type, title.trim(), body)
            }
            isSaving = false
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            entryId?.let { repository.delete(it) }
            onDone()
        }
    }
}
