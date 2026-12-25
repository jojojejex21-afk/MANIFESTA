package com.manifesta.app.ui.breathing

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.runtime.withFrameMillis
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.manifesta.app.R
import com.manifesta.app.data.breathing.BreathPhaseType
import com.manifesta.app.data.breathing.BreathingEngine
import com.manifesta.app.data.breathing.BreathingPattern
import com.manifesta.app.ui.components.ScreenTopBar

@StringRes
private fun BreathingPattern.labelRes(): Int = when (this) {
    BreathingPattern.BOX -> R.string.breath_box
    BreathingPattern.RELAX_478 -> R.string.breath_478
    BreathingPattern.CALM -> R.string.breath_calm
}

@StringRes
private fun BreathPhaseType.labelRes(): Int = when (this) {
    BreathPhaseType.INHALE -> R.string.breath_inhale
    BreathPhaseType.EXHALE -> R.string.breath_exhale
    BreathPhaseType.HOLD_FULL, BreathPhaseType.HOLD_EMPTY -> R.string.breath_hold
}

@Composable
fun BreathingScreen(onBack: () -> Unit) {
    var pattern by rememberSaveable { mutableStateOf(BreathingPattern.BOX) }
    var running by rememberSaveable { mutableStateOf(false) }
    var elapsed by rememberSaveable { mutableStateOf(0L) }

    // Waktu berjalan dihitung dari frame animasi, jadi gerakan lingkaran halus.
    LaunchedEffect(running, pattern) {
        if (!running) return@LaunchedEffect
        val start = withFrameMillis { it }
        while (true) {
            withFrameMillis { now -> elapsed = now - start }
        }
    }

    // Layar tetap menyala selama latihan.
    val view = LocalView.current
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    val state = if (running) BreathingEngine.stateAt(pattern, elapsed) else null
    val scale = state?.let { BreathingEngine.scaleFor(it.type, it.progress) } ?: 0.75f

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScreenTopBar(title = stringResource(R.string.feat_breathing), onBack = onBack)
            Text(
                text = stringResource(R.string.breath_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BreathingPattern.entries.forEach { option ->
                    FilterChip(
                        selected = option == pattern,
                        onClick = {
                            pattern = option
                            elapsed = 0L
                        },
                        label = { Text(stringResource(option.labelRes())) }
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
            Box(modifier = Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(260.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(state?.type?.labelRes() ?: R.string.breath_ready),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (state != null) {
                        Text(
                            text = state.secondsLeft.toString(),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.breath_cycles, state?.cycle ?: 0),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    running = !running
                    elapsed = 0L
                }
            ) {
                Text(stringResource(if (running) R.string.breath_stop else R.string.breath_start))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
