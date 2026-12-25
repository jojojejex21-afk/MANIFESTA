package com.manifesta.app.ui.goals

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.manifesta.app.ManifestaApplication
import com.manifesta.app.R
import com.manifesta.app.ui.components.ScreenTopBar
import com.manifesta.app.ui.components.SectionLabel

private val targetOptions = listOf(
    null to R.string.goal_target_none,
    30 to R.string.goal_target_30,
    90 to R.string.goal_target_90,
    180 to R.string.goal_target_180,
    365 to R.string.goal_target_365
)

@Composable
fun GoalEditorScreen(goalId: Long?, onClose: () -> Unit) {
    val container = (LocalContext.current.applicationContext as ManifestaApplication).container
    val viewModel: GoalEditorViewModel = viewModel(
        key = "goal_edit_$goalId",
        factory = viewModelFactory {
            initializer { GoalEditorViewModel(container.goalRepository, goalId) }
        }
    )
    val observed by viewModel.observed.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var newStep by remember { mutableStateOf("") }

    val saveAndClose: () -> Unit = { viewModel.save(onClose) }
    BackHandler(onBack = saveAndClose)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            ScreenTopBar(
                title = stringResource(
                    if (goalId == null) R.string.goal_editor_new else R.string.goal_editor_edit
                ),
                onBack = saveAndClose
            ) {
                if (goalId != null) {
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.editor_delete)
                        )
                    }
                }
                TextButton(onClick = saveAndClose) { Text(stringResource(R.string.editor_save)) }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = viewModel.title,
                    onValueChange = viewModel::onTitleChange,
                    label = { Text(stringResource(R.string.goal_title_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = viewModel.note,
                    onValueChange = viewModel::onNoteChange,
                    label = { Text(stringResource(R.string.goal_note_hint)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                SectionLabel(R.string.goal_target_label)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    targetOptions.forEach { (days, label) ->
                        val selected = viewModel.targetDay ==
                            days?.let { viewModel.today + it }
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setTarget(days) },
                            label = { Text(stringResource(label)) }
                        )
                    }
                }
                viewModel.targetDay?.let { day ->
                    Text(
                        text = stringResource(R.string.goal_target_set, formatDay(day)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SectionLabel(R.string.goal_steps_title)
                val goal = observed
                if (goalId != null && goal != null) {
                    goal.milestones.forEach { step ->
                        StepRow(
                            text = step.text,
                            done = step.done,
                            onToggle = { viewModel.toggleStep(step) },
                            onDelete = { viewModel.deleteStep(step) }
                        )
                    }
                } else {
                    viewModel.drafts.forEachIndexed { index, text ->
                        StepRow(
                            text = text,
                            done = null,
                            onToggle = {},
                            onDelete = { viewModel.removeDraft(index) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newStep,
                        onValueChange = { newStep = it },
                        label = { Text(stringResource(R.string.goal_step_hint)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            viewModel.addStep(newStep)
                            newStep = ""
                        },
                        enabled = newStep.isNotBlank()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.goal_step_add)
                        )
                    }
                }

                if (goalId != null && goal != null) {
                    OutlinedButton(
                        onClick = viewModel::toggleAchieved,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(
                                if (goal.isAchieved) R.string.goal_achieved_undo
                                else R.string.goal_achieved_mark
                            )
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.goal_delete_title)) },
            text = { Text(stringResource(R.string.editor_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.delete(onClose)
                }) { Text(stringResource(R.string.editor_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.editor_cancel))
                }
            }
        )
    }
}

/** [done] null = langkah draft (belum bisa dicentang). */
@Composable
private fun StepRow(
    text: String,
    done: Boolean?,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (done != null) {
            Checkbox(checked = done, onCheckedChange = { onToggle() })
        } else {
            Spacer(Modifier.padding(start = 12.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.goal_step_delete)
            )
        }
    }
}
