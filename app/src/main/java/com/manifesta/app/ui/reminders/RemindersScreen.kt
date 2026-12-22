package com.manifesta.app.ui.reminders

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.manifesta.app.ManifestaApplication
import com.manifesta.app.R
import com.manifesta.app.data.reminders.Reminder
import com.manifesta.app.data.reminders.ReminderKind
import com.manifesta.app.reminders.ExactAlarms
import com.manifesta.app.ui.components.ScreenTopBar

@Composable
fun RemindersScreen(
    onBack: () -> Unit,
    onNew: () -> Unit,
    onOpen: (Long) -> Unit
) {
    val context = LocalContext.current
    val container = (context.applicationContext as ManifestaApplication).container
    val viewModel: RemindersViewModel = viewModel(
        key = "reminders",
        factory = viewModelFactory { initializer { RemindersViewModel(container.reminderRepository) } }
    )
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()

    var notificationsOk by remember { mutableStateOf(PermissionStatus.notificationsGranted(context)) }
    var exactOk by remember { mutableStateOf(ExactAlarms.isAllowed(context)) }
    var batteryOk by remember { mutableStateOf(BatteryStatus.isIgnoringOptimizations(context)) }
    var tipDismissed by remember { mutableStateOf(BatteryStatus.isTipDismissed(context)) }
    // Dicek ulang setiap kembali dari layar pengaturan sistem.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationsOk = PermissionStatus.notificationsGranted(context)
        exactOk = ExactAlarms.isAllowed(context)
        batteryOk = BatteryStatus.isIgnoringOptimizations(context)
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notificationsOk = granted }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                ScreenTopBar(title = stringResource(R.string.reminders_title), onBack = onBack)
                val list = reminders
                if (list == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!notificationsOk) {
                            item(key = "perm_notif") {
                                PermissionBanner(
                                    title = R.string.perm_notif_title,
                                    body = R.string.perm_notif_body,
                                    onAllow = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationLauncher.launch(
                                                android.Manifest.permission.POST_NOTIFICATIONS
                                            )
                                        } else {
                                            PermissionStatus.openNotificationSettings(context)
                                        }
                                    },
                                    onOpenSettings = { PermissionStatus.openNotificationSettings(context) }
                                )
                            }
                        }
                        val needsExact = list.any { it.enabled && it.kind == ReminderKind.REMINDER }
                        if (!exactOk && needsExact) {
                            item(key = "perm_exact") {
                                PermissionBanner(
                                    title = R.string.perm_exact_title,
                                    body = R.string.perm_exact_body,
                                    onAllow = { PermissionStatus.openExactAlarmSettings(context) },
                                    onOpenSettings = null
                                )
                            }
                        }
                        if (!batteryOk && !tipDismissed && list.any { it.enabled }) {
                            item(key = "tip_battery") {
                                BatteryTipCard(
                                    onBatterySettings = { BatteryStatus.openBatterySettings(context) },
                                    onAppSettings = { BatteryStatus.openAppSettings(context) },
                                    onDismiss = {
                                        BatteryStatus.dismissTip(context)
                                        tipDismissed = true
                                    }
                                )
                            }
                        }
                        if (list.isEmpty()) {
                            item(key = "empty") { EmptyReminders() }
                        }
                        items(list, key = { it.id }) { reminder ->
                            ReminderCard(
                                reminder = reminder,
                                onClick = { onOpen(reminder.id) },
                                onToggle = { viewModel.setEnabled(reminder.id, it) }
                            )
                        }
                    }
                }
            }
            FloatingActionButton(
                onClick = onNew,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.reminder_new))
            }
        }
    }
}

@Composable
private fun PermissionBanner(
    title: Int,
    body: Int,
    onAllow: () -> Unit,
    onOpenSettings: (() -> Unit)?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onAllow) { Text(stringResource(R.string.perm_allow)) }
                if (onOpenSettings != null) {
                    TextButton(onClick = onOpenSettings) {
                        Text(stringResource(R.string.perm_open_settings))
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryTipCard(
    onBatterySettings: () -> Unit,
    onAppSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.tip_battery_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.tip_battery_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onBatterySettings) { Text(stringResource(R.string.tip_battery_settings)) }
                TextButton(onClick = onAppSettings) { Text(stringResource(R.string.tip_app_settings)) }
            }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.tip_dismiss)) }
        }
    }
}

@Composable
private fun ReminderCard(reminder: Reminder, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    val context = LocalContext.current
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatTime(reminder.hour, reminder.minute),
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (reminder.enabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                val kindLabel = stringResource(
                    if (reminder.kind == ReminderKind.ALARM) R.string.reminder_kind_alarm
                    else R.string.reminder_kind_reminder
                )
                val title = if (reminder.label.isBlank()) kindLabel else "${reminder.label} · $kindLabel"
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = formatDays(context, reminder.daysMask),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = reminder.enabled, onCheckedChange = onToggle)
        }
    }
}

@Composable
private fun EmptyReminders() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.Alarm,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.reminder_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.reminder_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
