package com.manifesta.app.ui.frequency

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.manifesta.app.R
import com.manifesta.app.data.frequency.FrequencyPlayer
import com.manifesta.app.data.frequency.FrequencyPreset
import com.manifesta.app.ui.components.ScreenTopBar

private val MINUTE_OPTIONS = listOf(0, 5, 10, 20, 30)

@Composable
fun FrequencyScreen(onBack: () -> Unit) {
    val player = remember { FrequencyPlayer() }
    DisposableEffect(Unit) { onDispose { player.stop() } }

    val playing by player.playing.collectAsState()
    val remaining by player.remainingSeconds.collectAsState()
    var preset by rememberSaveable { mutableStateOf(FrequencyPreset.HZ_528) }
    var minutes by rememberSaveable { mutableIntStateOf(10) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        ScreenTopBar(title = stringResource(R.string.feat_frequency), onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.freq_intro),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.freq_choose_tone),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FrequencyPreset.entries.forEach { p ->
                    FilterChip(
                        selected = preset == p,
                        enabled = !playing,
                        onClick = { preset = p },
                        label = { Text(p.label()) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.freq_benefit_label, preset.label()),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(preset.benefitRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.freq_timer),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MINUTE_OPTIONS.forEach { m ->
                    FilterChip(
                        selected = minutes == m,
                        enabled = !playing,
                        onClick = { minutes = m },
                        label = {
                            Text(
                                if (m == 0) stringResource(R.string.freq_no_limit)
                                else stringResource(R.string.freq_minutes, m)
                            )
                        }
                    )
                }
            }

            Spacer(Modifier.height(32.dp))
            Button(
                onClick = { if (playing) player.stop() else player.start(preset, minutes) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(stringResource(if (playing) R.string.freq_stop else R.string.freq_play))
            }

            Spacer(Modifier.height(12.dp))
            if (playing) {
                val left = remaining
                Text(
                    text = if (left != null) {
                        stringResource(R.string.freq_remaining, formatMmSs(left))
                    } else {
                        stringResource(R.string.freq_playing)
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.freq_disclaimer),
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun formatMmSs(totalSeconds: Int): String =
    "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)
