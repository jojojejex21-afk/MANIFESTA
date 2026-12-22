package com.manifesta.app.ui.reminders

import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.manifesta.app.ManifestaApplication
import com.manifesta.app.R
import com.manifesta.app.data.reminders.ReminderKind
import com.manifesta.app.data.reminders.ReminderRules
import com.manifesta.app.data.reminders.ReminderSound
import com.manifesta.app.ui.components.ScreenTopBar
import com.manifesta.app.ui.components.SectionLabel
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ReminderEditorScreen(reminderId: Long?, onClose: () -> Unit) {
    val context = LocalContext.current
    val container = (context.applicationContext as ManifestaApplication).container
    val viewModel: ReminderEditorViewModel = viewModel(
        key = "reminder_edit_$reminderId",
        factory = viewModelFactory {
            initializer { ReminderEditorViewModel(container.reminderRepository, reminderId) }
        }
    )
    var showDelete by remember { mutableStateOf(false) }

    val soundType = if (viewModel.kind == ReminderKind.ALARM) RingtoneManager.TYPE_ALARM
    else RingtoneManager.TYPE_NOTIFICATION
    val defaultSound: Uri? = RingtoneManager.getDefaultUri(soundType)
    val pickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val picked = result.data?.let {
                IntentCompat.getParcelableExtra(it, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            }
            viewModel.setSound(ReminderSound.fromPicked(picked?.toString(), defaultSound?.toString()))
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 16.dp)
        ) {
            // Kembali tanpa menyimpan membatalkan perubahan; hanya tombol Simpan yang menjadwalkan.
            ScreenTopBar(
                title = stringResource(
                    if (reminderId == null) R.string.reminder_new else R.string.reminder_edit
                ),
                onBack = onClose
            ) {
                if (reminderId != null) {
                    IconButton(onClick = { showDelete = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.editor_delete)
                        )
                    }
                }
                TextButton(
                    onClick = { viewModel.save(onClose) },
                    enabled = viewModel.isLoaded
                ) { Text(stringResource(R.string.editor_save)) }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReminderKind.entries.forEach { option ->
                        FilterChip(
                            selected = option == viewModel.kind,
                            onClick = { viewModel.setKind(option) },
                            label = {
                                Text(
                                    stringResource(
                                        if (option == ReminderKind.ALARM) R.string.reminder_kind_alarm
                                        else R.string.reminder_kind_reminder
                                    )
                                )
                            }
                        )
                    }
                }

                SectionLabel(R.string.reminder_time)
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, minute -> viewModel.setTime(hour, minute) },
                            viewModel.hour,
                            viewModel.minute,
                            DateFormat.is24HourFormat(context)
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formatTime(viewModel.hour, viewModel.minute),
                        style = MaterialTheme.typography.headlineMedium
                    )
                }

                SectionLabel(R.string.reminder_days)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DayOfWeek.entries.forEach { day ->
                        FilterChip(
                            selected = day in ReminderRules.daysOf(viewModel.daysMask),
                            onClick = { viewModel.toggleDay(day) },
                            label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault())) }
                        )
                    }
                }
                Text(
                    text = formatDays(context, viewModel.daysMask),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                OutlinedTextField(
                    value = viewModel.label,
                    onValueChange = viewModel::onLabelChange,
                    label = { Text(stringResource(R.string.reminder_label_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.reminder_vibration),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    )
                    Switch(checked = viewModel.vibrate, onCheckedChange = viewModel::setVibrate)
                }

                SectionLabel(R.string.reminder_sound)
                OutlinedButton(
                    onClick = {
                        val existing = ReminderSound.existingForPicker(
                            viewModel.soundUri,
                            defaultSound?.toString()
                        )?.let { Uri.parse(it) }
                        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, soundType)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, defaultSound)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
                        pickerLauncher.launch(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(soundLabel(context, viewModel.soundUri))
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.reminder_delete_title)) },
            text = { Text(stringResource(R.string.editor_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    viewModel.delete(onClose)
                }) { Text(stringResource(R.string.editor_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) {
                    Text(stringResource(R.string.editor_cancel))
                }
            }
        )
    }
}
