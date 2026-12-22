package com.manifesta.app.ui.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.manifesta.app.ManifestaApplication
import com.manifesta.app.R
import com.manifesta.app.data.backup.BackupException
import com.manifesta.app.data.backup.BackupPolicy
import com.manifesta.app.data.backup.BackupService
import com.manifesta.app.data.backup.PassphraseCheck
import com.manifesta.app.ui.components.ScreenTopBar
import com.manifesta.app.ui.security.JournalGate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private sealed interface BackupStatus {
    data class Exported(val count: Int) : BackupStatus
    data class Restored(val imported: Int, val alreadyPresent: Int) : BackupStatus
    data class Failed(@StringRes val message: Int) : BackupStatus
}

/** Cadangan memuat seluruh isi jurnal, jadi layar ini ikut dilindungi kunci jurnal bila menyala. */
@Composable
fun BackupScreen(onBack: () -> Unit) {
    JournalGate(onBack = onBack) { BackupContent(onBack) }
}

@Composable
private fun BackupContent(onBack: () -> Unit) {
    val context = LocalContext.current
    val service = (context.applicationContext as ManifestaApplication).container.backupService
    val scope = rememberCoroutineScope()

    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<BackupStatus?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var pendingExportPassphrase by remember { mutableStateOf<CharArray?>(null) }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val passphrase = pendingExportPassphrase
        pendingExportPassphrase = null
        if (uri != null && passphrase != null) {
            busy = true
            status = null
            scope.launch {
                status = runExport(context, service, uri, passphrase)
                busy = false
            }
        } else {
            passphrase?.fill('\u0000')
        }
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) restoreUri = uri
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScreenTopBar(title = stringResource(R.string.backup_title), onBack = onBack)
            Text(
                text = stringResource(R.string.backup_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.backup_warning),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            Button(
                onClick = { showExportDialog = true },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.backup_export)) }

            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.backup_restore_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = { openLauncher.launch(arrayOf("*/*")) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.backup_restore)) }

            if (busy) {
                Row {
                    CircularProgressIndicator(modifier = Modifier.padding(end = 12.dp))
                    Text(
                        text = stringResource(R.string.backup_working),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            StatusText(status)
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showExportDialog) {
        PassphraseDialog(
            title = R.string.backup_dialog_export_title,
            askConfirmation = true,
            onConfirm = { passphrase ->
                showExportDialog = false
                pendingExportPassphrase = passphrase
                createLauncher.launch(BackupPolicy.fileName(LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)))
            },
            onDismiss = { showExportDialog = false }
        )
    }
    restoreUri?.let { uri ->
        PassphraseDialog(
            title = R.string.backup_dialog_restore_title,
            askConfirmation = false,
            onConfirm = { passphrase ->
                restoreUri = null
                busy = true
                status = null
                scope.launch {
                    status = runRestore(context, service, uri, passphrase)
                    busy = false
                }
            },
            onDismiss = { restoreUri = null }
        )
    }
}

@Composable
private fun StatusText(status: BackupStatus?) {
    val text = when (status) {
        null -> return
        is BackupStatus.Exported -> stringResource(R.string.backup_done_export, status.count)
        is BackupStatus.Restored ->
            stringResource(R.string.backup_done_restore, status.imported, status.alreadyPresent)
        is BackupStatus.Failed -> stringResource(status.message)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = if (status is BackupStatus.Failed) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun PassphraseDialog(
    @StringRes title: Int,
    askConfirmation: Boolean,
    onConfirm: (CharArray) -> Unit,
    onDismiss: () -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val check = BackupPolicy.check(passphrase, if (askConfirmation) confirmation else null)
    val keyboard = KeyboardOptions(keyboardType = KeyboardType.Password)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text(stringResource(R.string.backup_passphrase)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = keyboard
                )
                if (askConfirmation) {
                    OutlinedTextField(
                        value = confirmation,
                        onValueChange = { confirmation = it },
                        label = { Text(stringResource(R.string.backup_passphrase_confirm)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = keyboard
                    )
                    val hint = when {
                        check == PassphraseCheck.TOO_SHORT -> R.string.backup_passphrase_rules
                        check == PassphraseCheck.MISMATCH && confirmation.isNotEmpty() ->
                            R.string.backup_passphrase_mismatch
                        else -> null
                    }
                    hint?.let {
                        Text(
                            text = stringResource(it),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(passphrase.toCharArray()) },
                enabled = if (askConfirmation) check == PassphraseCheck.OK else passphrase.isNotEmpty()
            ) { Text(stringResource(R.string.backup_continue)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.editor_cancel)) }
        }
    )
}

private suspend fun runExport(
    context: android.content.Context,
    service: BackupService,
    uri: Uri,
    passphrase: CharArray
): BackupStatus = try {
    val file = service.createBackup(passphrase)
    withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(file.bytes) }
            ?: throw IOException("Tidak bisa membuka berkas tujuan")
    }
    BackupStatus.Exported(file.entryCount)
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    BackupStatus.Failed(R.string.backup_error_generic)
} finally {
    passphrase.fill('\u0000')
}

private suspend fun runRestore(
    context: android.content.Context,
    service: BackupService,
    uri: Uri,
    passphrase: CharArray
): BackupStatus = try {
    val bytes = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IOException("Tidak bisa membaca berkas")
    }
    val summary = service.restore(bytes, passphrase)
    BackupStatus.Restored(summary.imported, summary.alreadyPresent)
} catch (e: CancellationException) {
    throw e
} catch (e: BackupException) {
    BackupStatus.Failed(
        when (e.reason) {
            BackupException.Reason.NOT_A_BACKUP -> R.string.backup_error_invalid
            BackupException.Reason.UNSUPPORTED_VERSION -> R.string.backup_error_version
            BackupException.Reason.WRONG_PASSPHRASE_OR_CORRUPT -> R.string.backup_error_wrong
        }
    )
} catch (e: Exception) {
    BackupStatus.Failed(R.string.backup_error_generic)
} finally {
    passphrase.fill('\u0000')
}
