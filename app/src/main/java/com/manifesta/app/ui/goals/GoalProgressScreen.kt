package com.manifesta.app.ui.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.manifesta.app.ManifestaApplication
import com.manifesta.app.R
import com.manifesta.app.data.goals.GoalRules
import com.manifesta.app.ui.components.ScreenTopBar
import com.manifesta.app.ui.components.SectionLabel
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun GoalProgressScreen(onBack: () -> Unit, onOpenGoal: (Long) -> Unit) {
    val container = (LocalContext.current.applicationContext as ManifestaApplication).container
    val viewModel: GoalsViewModel = viewModel(
        key = "goals_progress",
        factory = viewModelFactory { initializer { GoalsViewModel(container.goalRepository) } }
    )
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now().toEpochDay() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 8.dp)
        ) {
            ScreenTopBar(title = stringResource(R.string.feat_goal_progress), onBack = onBack)
            val list = goals
            when {
                list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                list.isEmpty() -> Text(
                    text = stringResource(R.string.gp_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
                else -> {
                    val stats = GoalRules.stats(list, today)
                    val active = list.filter { !it.isAchieved }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "stats") {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                StatCard(
                                    value = stats.active.toString(),
                                    label = stringResource(R.string.gp_active),
                                    modifier = Modifier.weight(1f)
                                )
                                StatCard(
                                    value = stats.achieved.toString(),
                                    label = stringResource(R.string.gp_achieved),
                                    modifier = Modifier.weight(1f)
                                )
                                StatCard(
                                    value = stringResource(
                                        R.string.gp_percent,
                                        (stats.averageProgress * 100).roundToInt()
                                    ),
                                    label = stringResource(R.string.gp_average),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (stats.upcoming.isNotEmpty()) {
                            item(key = "upcoming_label") { SectionLabel(R.string.gp_upcoming) }
                            items(stats.upcoming, key = { "up_${it.id}" }) { goal ->
                                GoalCard(goal = goal, today = today, onClick = { onOpenGoal(goal.id) })
                            }
                        }
                        if (active.isNotEmpty()) {
                            item(key = "active_label") { SectionLabel(R.string.gp_in_progress) }
                            items(active, key = { "act_${it.id}" }) { goal ->
                                GoalCard(goal = goal, today = today, onClick = { onOpenGoal(goal.id) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
