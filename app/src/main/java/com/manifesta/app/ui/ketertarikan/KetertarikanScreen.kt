package com.manifesta.app.ui.ketertarikan

import android.content.Context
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.manifesta.app.R
import com.manifesta.app.ui.components.ScreenTopBar
import java.time.LocalDate

/** Penyimpanan lokal sederhana untuk latihan ini (tidak dikirim ke mana pun). */
class KetertarikanStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("manifesta_ketertarikan", Context.MODE_PRIVATE)

    fun get(key: String): String = prefs.getString(key, "") ?: ""

    fun put(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun evidenceToday(): List<String> =
        get(evidenceKey()).lines().filter { it.isNotBlank() }

    fun addEvidence(line: String) {
        val current = get(evidenceKey())
        put(evidenceKey(), if (current.isBlank()) line else current + "\n" + line)
    }

    private fun evidenceKey() = "bukti_" + LocalDate.now().toString()
}

/**
 * Formula tiga tahap dari buku, ditulis ulang dengan kata-kata sendiri:
 * 1) Kejelasan lewat kontras, 2) Perhatian pada kata, 3) Kerelaan dan buku bukti.
 * Ini latihan refleksi, bukan janji hasil.
 */
@Composable
fun KetertarikanScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { KetertarikanStore(context) }

    var step by rememberSaveable { mutableIntStateOf(0) }
    var tidakDisukai by rememberSaveable { mutableStateOf(store.get("kontras_tidak")) }
    var diinginkan by rememberSaveable { mutableStateOf(store.get("kontras_ingin")) }
    var kalimat by rememberSaveable { mutableStateOf(store.get("kalimat_proses")) }
    var keraguan by rememberSaveable { mutableStateOf(store.get("keraguan")) }
    var penggantiKeraguan by rememberSaveable { mutableStateOf(store.get("pengganti_keraguan")) }
    var gelembungMasuk by rememberSaveable { mutableStateOf(store.get("gelembung_masuk")) }
    var gelembungKeluar by rememberSaveable { mutableStateOf(store.get("gelembung_keluar")) }
    var buktiBaru by rememberSaveable { mutableStateOf("") }
    var bukti by remember { mutableStateOf(store.evidenceToday()) }

    val stepLabels = listOf(R.string.kt_step_1, R.string.kt_step_2, R.string.kt_step_3)

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        ScreenTopBar(title = stringResource(R.string.feat_ketertarikan), onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                stepLabels.forEachIndexed { i, label ->
                    FilterChip(
                        selected = step == i,
                        onClick = { step = i },
                        label = { Text(stringResource(label)) }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            when (step) {
                0 -> {
                    Text(stringResource(R.string.kt_title_1), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.kt_hint_1),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tidakDisukai,
                        onValueChange = { tidakDisukai = it },
                        label = { Text(stringResource(R.string.kt_label_dislike)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = diinginkan,
                        onValueChange = { diinginkan = it },
                        label = { Text(stringResource(R.string.kt_label_like)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.kt_question),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            store.put("kontras_tidak", tidakDisukai)
                            store.put("kontras_ingin", diinginkan)
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text(stringResource(R.string.kt_save)) }
                }

                1 -> {
                    Text(stringResource(R.string.kt_title_2), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.kt_hint_2),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    val phrases = listOf(
                        R.string.kt_phrase_1, R.string.kt_phrase_2,
                        R.string.kt_phrase_3, R.string.kt_phrase_4
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val phraseTexts = phrases.map { stringResource(it) }
                        phraseTexts.forEach { text ->
                            FilterChip(
                                selected = kalimat == text,
                                onClick = { kalimat = text },
                                label = { Text(text) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = kalimat,
                        onValueChange = { kalimat = it },
                        label = { Text(stringResource(R.string.kt_label_sentence)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { store.put("kalimat_proses", kalimat) },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text(stringResource(R.string.kt_save)) }
                }

                else -> {
                    Text(stringResource(R.string.kt_title_3), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.kt_hint_3),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = keraguan,
                        onValueChange = { keraguan = it },
                        label = { Text(stringResource(R.string.kt_label_doubt)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = penggantiKeraguan,
                        onValueChange = { penggantiKeraguan = it },
                        label = { Text(stringResource(R.string.kt_label_replacement)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = gelembungMasuk,
                        onValueChange = { gelembungMasuk = it },
                        label = { Text(stringResource(R.string.kt_label_in)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = gelembungKeluar,
                        onValueChange = { gelembungKeluar = it },
                        label = { Text(stringResource(R.string.kt_label_out)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            store.put("keraguan", keraguan)
                            store.put("pengganti_keraguan", penggantiKeraguan)
                            store.put("gelembung_masuk", gelembungMasuk)
                            store.put("gelembung_keluar", gelembungKeluar)
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text(stringResource(R.string.kt_save)) }

                    Spacer(Modifier.height(24.dp))
                    Text(stringResource(R.string.kt_evidence_title), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = buktiBaru,
                        onValueChange = { buktiBaru = it },
                        label = { Text(stringResource(R.string.kt_evidence_label)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (buktiBaru.isNotBlank()) {
                                store.addEvidence(buktiBaru.trim())
                                bukti = store.evidenceToday()
                                buktiBaru = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text(stringResource(R.string.kt_evidence_add)) }
                    Spacer(Modifier.height(8.dp))
                    bukti.forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { step-- },
                    enabled = step > 0,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text(stringResource(R.string.kt_prev)) }
                Button(
                    onClick = { step++ },
                    enabled = step < 2,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text(stringResource(R.string.kt_next)) }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.kt_disclaimer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
