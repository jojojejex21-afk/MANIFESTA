package com.manifesta.app.ui.challenge

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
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
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.manifesta.app.ManifestaApplication
import com.manifesta.app.R
import com.manifesta.app.data.challenge.ChallengeRules
import com.manifesta.app.data.challenge.ChallengeType
import com.manifesta.app.ui.components.ScreenTopBar

@StringRes
private fun ChallengeType.titleRes(): Int = when (this) {
    ChallengeType.SEVEN -> R.string.feat_challenge7
    ChallengeType.THIRTY -> R.string.feat_challenge30
}

@StringRes
private fun ChallengeType.descriptionRes(): Int = when (this) {
    ChallengeType.SEVEN -> R.string.feat_challenge7_desc
    ChallengeType.THIRTY -> R.string.feat_challenge30_desc
}

@ArrayRes
private fun ChallengeType.tasksRes(): Int = when (this) {
    ChallengeType.SEVEN -> R.array.challenge7_tasks
    ChallengeType.THIRTY -> R.array.challenge30_tasks
}

@Composable
fun ChallengeScreen(type: ChallengeType, onBack: () -> Unit) {
    val container = (LocalContext.current.applicationContext as ManifestaApplication).container
    val viewModel: ChallengeViewModel = viewModel(
        key = "challenge_${type.id}",
        factory = viewModelFactory {
            initializer { ChallengeViewModel(container.challengeRepository, type) }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tasks = stringArrayResource(type.tasksRes())
    var showReset by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 8.dp)
        ) {
            val current = state
            ScreenTopBar(title = stringResource(type.titleRes()), onBack = onBack) {
                if (current != null && current.started) {
                    IconButton(onClick = { showReset = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.ch_reset)
                        )
                    }
                }
            }
            when {
                current == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                !current.started -> NotStarted(type = type, onStart = viewModel::start)
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "summary") {
                        Summary(
                            done = current.doneDays.size,
                            total = type.length,
                            currentDay = current.currentDay,
                            finished = current.finished
                        )
                    }
                    items((1..type.length).toList(), key = { it }) { day ->
                        DayRow(
                            day = day,
                            task = tasks[day - 1],
                            done = day in current.doneDays,
                            isCurrent = day == current.currentDay,
                            enabled = ChallengeRules.canComplete(day, current.currentDay),
                            onToggle = { viewModel.setDayDone(day, it) }
                        )
                    }
                }
            }
        }
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            title = { Text(stringResource(R.string.ch_reset_title)) },
            text = { Text(stringResource(R.string.ch_reset_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showReset = false
                    viewModel.reset()
                }) { Text(stringResource(R.string.ch_reset)) }
            },
            dismissButton = {
                TextButton(onClick = { showReset = false }) {
                    Text(stringResource(R.string.editor_cancel))
                }
            }
        )
    }
}

@Composable
private fun NotStarted(type: ChallengeType, onStart: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(type.descriptionRes()),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.ch_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onStart) { Text(stringResource(R.string.ch_start)) }
    }
}

@Composable
private fun Summary(done: Int, total: Int, currentDay: Int, finished: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (finished) stringResource(R.string.ch_finished_title)
                else stringResource(R.string.ch_day_of, currentDay, total),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { done.toFloat() / total },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surface
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (finished) stringResource(R.string.ch_finished_body)
                else stringResource(R.string.ch_progress, done, total),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun DayRow(
    day: Int,
    task: String,
    done: Boolean,
    isCurrent: Boolean,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = done, onCheckedChange = onToggle, enabled = enabled)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ch_day_label, day) +
                        if (isCurrent) " · " + stringResource(R.string.ch_today) else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = task,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
