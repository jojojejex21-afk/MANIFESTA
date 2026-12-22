package com.manifesta.app.ui.learning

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.manifesta.app.data.learning.LessonRules
import com.manifesta.app.ui.components.ScreenTopBar

@Composable
private fun rememberAcademyViewModel(): AcademyViewModel {
    val container = (LocalContext.current.applicationContext as ManifestaApplication).container
    return viewModel(
        key = "academy",
        factory = viewModelFactory {
            initializer { AcademyViewModel(container.lessonProgressStore) }
        }
    )
}

@Composable
fun AcademyListScreen(onBack: () -> Unit, onOpen: (Int) -> Unit) {
    val viewModel = rememberAcademyViewModel()
    val completed by viewModel.completed.collectAsStateWithLifecycle()
    val titles = stringArrayResource(R.array.academy_titles)
    val summaries = stringArrayResource(R.array.academy_summaries)
    val doneCount = LessonRules.completedCount(completed, titles.size)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 8.dp)
        ) {
            ScreenTopBar(title = stringResource(R.string.feat_academy), onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "progress") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.academy_intro),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { doneCount.toFloat() / titles.size },
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surface
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.academy_progress, doneCount, titles.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                items(titles.size, key = { it }) { index ->
                    LessonCard(
                        number = index + 1,
                        title = titles[index],
                        summary = summaries[index],
                        completed = LessonRules.academyId(index) in completed,
                        onClick = { onOpen(index) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LessonCard(
    number: Int,
    title: String,
    summary: String,
    completed: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (completed) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (completed) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = stringResource(R.string.academy_done),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(
                        text = number.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun AcademyLessonScreen(index: Int, onBack: () -> Unit) {
    val safeIndex = index.coerceIn(0, LearningContent.academyBodies.size - 1)
    val viewModel = rememberAcademyViewModel()
    val completed by viewModel.completed.collectAsStateWithLifecycle()
    val titles = stringArrayResource(R.array.academy_titles)
    val body = stringArrayResource(LearningContent.academyBodies[safeIndex])
    val isDone = LessonRules.academyId(safeIndex) in completed

    LessonReader(
        barTitle = stringResource(R.string.feat_academy),
        label = stringResource(R.string.academy_lesson_n, safeIndex + 1),
        title = titles[safeIndex],
        paragraphs = body,
        onBack = onBack,
        footer = {
            if (isDone) {
                OutlinedButton(
                    onClick = { viewModel.setCompleted(safeIndex, false) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.academy_mark_undo)) }
            } else {
                Button(
                    onClick = { viewModel.setCompleted(safeIndex, true) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.academy_mark_done)) }
            }
        }
    )
}
