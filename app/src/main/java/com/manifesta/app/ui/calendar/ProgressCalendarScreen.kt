package com.manifesta.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.manifesta.app.ManifestaApplication
import com.manifesta.app.R
import com.manifesta.app.data.calendar.CalendarRules
import com.manifesta.app.data.calendar.DayActivity
import com.manifesta.app.ui.components.ScreenTopBar
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun ProgressCalendarScreen(onBack: () -> Unit) {
    val container = (LocalContext.current.applicationContext as ManifestaApplication).container
    val viewModel: ProgressCalendarViewModel = viewModel(
        key = "calendar",
        factory = viewModelFactory {
            initializer { ProgressCalendarViewModel(container.progressCalendarRepository) }
        }
    )
    val activity by viewModel.activity.collectAsStateWithLifecycle()
    val firstDay = remember { WeekFields.of(Locale.getDefault()).firstDayOfWeek }
    val month = viewModel.month
    val monthTitle = remember(month) {
        month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault()))
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 8.dp)
        ) {
            ScreenTopBar(title = stringResource(R.string.feat_calendar), onBack = onBack)
            val data = activity
            if (data == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "header") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = viewModel::previousMonth) {
                                Icon(
                                    imageVector = Icons.Outlined.ChevronLeft,
                                    contentDescription = stringResource(R.string.cal_prev_month)
                                )
                            }
                            Text(
                                text = monthTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = viewModel::nextMonth, enabled = viewModel.canGoNext) {
                                Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = stringResource(R.string.cal_next_month)
                                )
                            }
                            TextButton(onClick = viewModel::goToToday) {
                                Text(stringResource(R.string.ch_today))
                            }
                        }
                    }
                    item(key = "weekdays") { WeekdayHeader(firstDay) }
                    item(key = "grid") {
                        MonthGrid(
                            cells = remember(month, firstDay) { CalendarRules.monthGrid(month, firstDay) },
                            activity = data,
                            today = viewModel.today,
                            selected = viewModel.selectedDay,
                            onSelect = viewModel::selectDay
                        )
                    }
                    item(key = "summary") {
                        Text(
                            text = stringResource(
                                R.string.cal_active_days,
                                CalendarRules.activeDays(month, data)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    item(key = "detail") {
                        DayDetail(day = viewModel.selectedDay, activity = data[viewModel.selectedDay])
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekdayHeader(firstDay: DayOfWeek) {
    Row(modifier = Modifier.fillMaxWidth()) {
        for (offset in 0..6) {
            Text(
                text = firstDay.plus(offset.toLong()).getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MonthGrid(
    cells: List<Long?>,
    activity: Map<Long, DayActivity>,
    today: Long,
    selected: Long,
    onSelect: (Long) -> Unit
) {
    Column {
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        DayCell(
                            day = day,
                            intensity = CalendarRules.intensity(activity[day]?.kinds ?: 0),
                            isToday = day == today,
                            isSelected = day == selected,
                            onClick = { onSelect(day) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DayCell(
    day: Long,
    intensity: Int,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val background = when (intensity) {
        0 -> Color.Transparent
        1 -> MaterialTheme.colorScheme.primaryContainer
        2 -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }
    val textColor = if (intensity >= 3) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onSurface
    val borderWidth: Dp = if (isSelected) 2.dp else if (isToday) 1.dp else 0.dp

    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .padding(3.dp)
            .clip(CircleShape)
            .background(background)
            .then(
                if (borderWidth > 0.dp) Modifier.border(borderWidth, MaterialTheme.colorScheme.primary, CircleShape)
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = LocalDate.ofEpochDay(day).dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            color = textColor
        )
    }
}

@Composable
private fun DayDetail(day: Long, activity: DayActivity?) {
    val title = remember(day) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).format(LocalDate.ofEpochDay(day))
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (activity == null || activity.isEmpty) {
                Text(
                    text = stringResource(R.string.cal_no_activity),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                ActivityLine(R.string.cal_habits, activity.habits)
                ActivityLine(R.string.cal_ritual, activity.ritual)
                ActivityLine(R.string.cal_369, activity.method369)
                ActivityLine(R.string.cal_mood, activity.mood)
                ActivityLine(R.string.cal_journal, activity.journal)
            }
        }
    }
}

@Composable
private fun ActivityLine(label: Int, count: Int) {
    if (count <= 0) return
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
