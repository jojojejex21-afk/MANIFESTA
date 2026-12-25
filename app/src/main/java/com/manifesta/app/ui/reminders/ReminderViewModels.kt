package com.manifesta.app.ui.reminders

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.manifesta.app.data.reminders.Reminder
import com.manifesta.app.data.reminders.ReminderKind
import com.manifesta.app.data.reminders.ReminderRepository
import com.manifesta.app.data.reminders.ReminderRules
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalTime

class RemindersViewModel(private val repository: ReminderRepository) : ViewModel() {
    /** null = masih memuat. */
    val reminders: StateFlow<List<Reminder>?> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch { repository.setEnabled(id, enabled) }
    }
}

class ReminderEditorViewModel(
    private val repository: ReminderRepository,
    private val id: Long?,
    now: LocalTime = LocalTime.now(),
    private val clock: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private var _kind by mutableStateOf(ReminderKind.REMINDER)
    val kind: ReminderKind get() = _kind
    var hour by mutableStateOf((now.hour + 1) % 24)
        private set
    var minute by mutableStateOf(0)
        private set
    var daysMask by mutableStateOf(ReminderRules.ALL_DAYS)
        private set
    var label by mutableStateOf("")
        private set
    private var _vibrate by mutableStateOf(true)
    val vibrate: Boolean get() = _vibrate

    /** null = suara bawaan, "" = senyap, selain itu = URI nada pilihan. */
    var soundUri by mutableStateOf<String?>(null)
        private set
    var isLoaded by mutableStateOf(id == null)
        private set

    private var existing: Reminder? = null

    init {
        id?.let { reminderId ->
            viewModelScope.launch {
                repository.get(reminderId)?.let {
                    existing = it
                    _kind = it.kind
                    hour = it.hour
                    minute = it.minute
                    daysMask = it.daysMask
                    label = it.label
                    _vibrate = it.vibrate
                    soundUri = it.soundUri
                }
                isLoaded = true
            }
        }
    }

    fun setKind(value: ReminderKind) {
        // Nada alarm dan nada notifikasi berbeda jenis, jadi pilihan suara dikembalikan ke bawaan.
        if (_kind != value) soundUri = null
        _kind = value
    }

    fun setVibrate(value: Boolean) {
        _vibrate = value
    }

    fun setSound(value: String?) {
        soundUri = value
    }

    fun setTime(newHour: Int, newMinute: Int) {
        hour = newHour.coerceIn(0, 23)
        minute = newMinute.coerceIn(0, 59)
    }

    fun toggleDay(day: DayOfWeek) {
        daysMask = ReminderRules.toggleDay(daysMask, day)
    }

    fun onLabelChange(value: String) {
        label = value
    }

    /** Menyimpan dan menjadwalkan; pengingat baru langsung aktif. */
    fun save(onDone: () -> Unit) {
        if (!isLoaded) return
        val base = existing
        viewModelScope.launch {
            repository.save(
                Reminder(
                    id = base?.id ?: 0L,
                    label = label,
                    kind = kind,
                    hour = hour,
                    minute = minute,
                    daysMask = daysMask,
                    enabled = base?.enabled ?: true,
                    vibrate = vibrate,
                    soundUri = soundUri,
                    createdAt = base?.createdAt ?: clock()
                )
            )
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            id?.let { repository.delete(it) }
            onDone()
        }
    }
}
