package com.manifesta.app.ui.security

import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.manifesta.app.ManifestaApplication
import com.manifesta.app.R
import com.manifesta.app.data.security.JournalLockPolicy
import com.manifesta.app.security.BiometricAuth
import com.manifesta.app.ui.components.ScreenTopBar
import com.manifesta.app.ui.components.findActivity

/**
 * Membungkus layar jurnal. Jika kunci menyala dan belum diverifikasi, hanya layar terkunci yang tampil.
 * Selama berada di sini, layar diberi FLAG_SECURE (screenshot hitam dan pratinjau aplikasi terbaru kosong).
 */
@Composable
fun JournalGate(onBack: () -> Unit, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val container = (context.applicationContext as ManifestaApplication).container
    val lock = container.journalLock

    SecureWindowEffect()

    val locked = JournalLockPolicy.isLocked(
        enabled = container.journalLockSettings.isEnabled(),
        deviceCanAuthenticate = BiometricAuth.isAvailable(context),
        unlocked = lock.unlocked
    )
    if (!locked) {
        content()
        return
    }

    val title = stringResource(R.string.lock_prompt_title)
    val prompt: () -> Unit = {
        (context.findActivity() as? FragmentActivity)?.let { activity ->
            BiometricAuth.authenticate(activity, title) { ok -> if (ok) lock.onUnlocked() }
        }
    }
    LaunchedEffect(Unit) { prompt() }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "", onBack = onBack, modifier = Modifier.padding(horizontal = 8.dp))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.lock_locked_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.lock_locked_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = prompt) { Text(stringResource(R.string.lock_unlock)) }
        }
    }
}

@Composable
private fun SecureWindowEffect() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
}
