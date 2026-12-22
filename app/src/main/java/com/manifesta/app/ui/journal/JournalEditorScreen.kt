package com.manifesta.app.ui.journal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.manifesta.app.ManifestaApplication
import com.manifesta.app.R
import com.manifesta.app.data.journal.JournalType
import com.manifesta.app.ui.components.ScreenTopBar

@Composable
fun JournalEditorScreen(
    type: JournalType,
    entryId: Long?,
    onClose: () -> Unit
) {
    val container = (LocalContext.current.applicationContext as ManifestaApplication).container
    val viewModel: JournalEditorViewModel = viewModel(
        key = "journal_edit_${type.name}_$entryId",
        factory = viewModelFactory {
            initializer { JournalEditorViewModel(container.journalRepository, type, entryId) }
        }
    )
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Kembali (tombol atau gestur) menyimpan otomatis; entri baru yang kosong tidak disimpan.
    val saveAndClose: () -> Unit = { viewModel.save(onClose) }
    BackHandler(onBack = saveAndClose)

    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .imePadding()
                .padding(horizontal = 8.dp)
        ) {
            ScreenTopBar(
                title = stringResource(
                    if (entryId == null) R.string.editor_title_new else R.string.editor_title_edit
                ),
                onBack = saveAndClose
            ) {
                if (entryId != null) {
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.editor_delete)
                        )
                    }
                }
                TextButton(onClick = saveAndClose) {
                    Text(stringResource(R.string.editor_save))
                }
            }
            TextField(
                value = viewModel.title,
                onValueChange = viewModel::onTitleChange,
                placeholder = { Text(stringResource(R.string.editor_hint_title)) },
                textStyle = MaterialTheme.typography.headlineMedium,
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            TextField(
                value = viewModel.body,
                onValueChange = viewModel::onBodyChange,
                placeholder = { Text(stringResource(type.bodyHintRes())) },
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.editor_delete_title)) },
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
