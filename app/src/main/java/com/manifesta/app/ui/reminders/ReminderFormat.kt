package com.manifesta.app.ui.reminders

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import com.manifesta.app.R
import com.manifesta.app.data.reminders.ReminderSound
import com.manifesta.app.data.reminders.ReminderRules
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

fun formatTime(hour: Int, minute: Int): String =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(LocalTime.of(hour, minute))

fun formatDays(context: Context, mask: Int): String = when (mask) {
    0 -> context.getString(R.string.reminder_once)
    ReminderRules.ALL_DAYS -> context.getString(R.string.reminder_every_day)
    else -> DayOfWeek.entries
        .filter { it in ReminderRules.daysOf(mask) }
        .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
}

/** Nama suara untuk ditampilkan; nama nada pilihan dibaca dari sistem. */
fun soundLabel(context: Context, soundUri: String?): String = when (soundUri) {
    null -> context.getString(R.string.sound_default)
    ReminderSound.SILENT -> context.getString(R.string.sound_silent)
    else -> runCatching { RingtoneManager.getRingtone(context, Uri.parse(soundUri))?.getTitle(context) }
        .getOrNull() ?: context.getString(R.string.sound_custom)
}
