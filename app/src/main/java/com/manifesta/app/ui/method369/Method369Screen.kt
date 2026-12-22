package com.manifesta.app.ui.method369

import androidx.annotation.StringRes
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.manifesta.app.ManifestaApplication
import com.manifesta.app.R
import com.manifesta.app.data.method369.DayEntry
import com.manifesta.app.data.method369.DayStatus
import com.manifesta.app.data.method369.Method369Slot
import com.manifesta.app.ui.components.ScreenTopBar
import com.manifesta.app.ui.components.SectionLabel
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@StringRes
private fun Method369Slot.labelRes(): Int = when (this) {
    Method369Slot.MORNING -> R.string.m369_morning
    Method369Slot.AFTERNOON -> R.string.m369_afternoon
    Method369Slot.EVENING -> R.string.m369_evening
}

@StringRes
private fun Method369Slot.hintRes(): Int = when (this) {
    Method369Slot.MORNING -> R.string.m369_morning_hint
    Method369Slot.AFTERNOON -> R.string.m369_afternoon_hint
    Method369Slot.EVENING -> R.string.m369_evening_hint
}

@Composable
fun Method369Screen(onBack: () -> Unit) {
    val container = (LocalContext.current.applicationContext as ManifestaApplication).container
    val viewModel: Method369ViewModel = viewModel(
        key = "method369",
        factory = viewModelFactory {
            initializer { Method369ViewModel(container.method369Repository) }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "top") {
                ScreenTopBar(title = stringResource(R.string.feat_369), onBack = onBack)
            }
            item(key = "explain") {
                Text(
                    text = stringResource(R.string.m369_explain),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            item(key = "intention") {
                OutlinedTextField(
                    value = viewModel.intention,
                    onValueChange = viewModel::onIntentionChange,
                    label = { Text(stringResource(R.string.m369_intention_label)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val current = state
            if (current != null) {
                item(key = "streak") {
                    Text(
                        text = stringResource(R.string.m369_streak, current.streak),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                items(Method369Slot.entries, key = { it.name }) { slot ->
                    SlotCard(
                        slot = slot,
                        count = current.count(slot),
                        onAdd = { viewModel.adjust(slot, +1) },
                        onRemove = { viewModel.adjust(slot, -1) }
                    )
                }
                item(key = "week_label") { SectionLabel(R.string.m369_week) }
                item(key = "week") { WeekStrip(current.week) }
            }
        }
    }
}

@Composable
private fun SlotCard(
    slot: Method369Slot,
    count: Int,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(slot.labelRes()),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(slot.hintRes()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "$count/${slot.target}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(slot.target) { index ->
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(
                                if (index < count) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primaryContainer
                            )
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onRemove, enabled = count > 0) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = stringResource(R.string.m369_undo)
                    )
                }
                FilledTonalButton(onClick = onAdd, enabled = count < slot.target) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(Modifier.padding(start = 8.dp))
                    Text(stringResource(R.string.m369_add))
                }
            }
        }
    }
}

@Composable
private fun WeekStrip(days: List<DayEntry>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        days.forEach { entry ->
            val letter = LocalDate.ofEpochDay(entry.dayEpoch).dayOfWeek
                .getDisplayName(TextStyle.NARROW, Locale.getDefault())
            val color: Color = when (entry.status) {
                DayStatus.COMPLETE -> MaterialTheme.colorScheme.primary
                DayStatus.PARTIAL -> MaterialTheme.colorScheme.secondary
                DayStatus.NONE -> MaterialTheme.colorScheme.surfaceVariant
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
    }
}
