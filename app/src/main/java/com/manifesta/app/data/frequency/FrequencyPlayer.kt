package com.manifesta.app.data.frequency

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Memutar nada frekuensi lewat AudioTrack. Hanya berjalan selama aplikasi aktif;
 * pemutaran saat layar mati memerlukan layanan latar (belum termasuk).
 */
class FrequencyPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var track: AudioTrack? = null

    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing.asStateFlow()

    /** Sisa waktu dalam detik; null bila tanpa batas atau tidak sedang memutar. */
    private val _remainingSeconds = MutableStateFlow<Int?>(null)
    val remainingSeconds: StateFlow<Int?> = _remainingSeconds.asStateFlow()

    /** [durationMinutes] 0 berarti tanpa batas waktu. */
    @Synchronized
    fun start(preset: FrequencyPreset, durationMinutes: Int) {
        stop()
        val sr = ToneGenerator.SAMPLE_RATE
        val minBuffer = AudioTrack.getMinBufferSize(
            sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        val newTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sr)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuffer, sr))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        val total: Long? = if (durationMinutes > 0) durationMinutes.toLong() * 60L * sr else null
        track = newTrack
        _playing.value = true
        _remainingSeconds.value = total?.let { (it / sr).toInt() }
        newTrack.play()

        job = scope.launch {
            val chunk = ShortArray(CHUNK_SIZE)
            var index = 0L
            try {
                while (isActive) {
                    if (total != null && index >= total) break
                    for (i in chunk.indices) {
                        val n = index + i
                        chunk[i] = ToneGenerator.sampleValue(
                            n, preset.hz, sr, ToneGenerator.fadeGain(n, total)
                        )
                    }
                    newTrack.write(chunk, 0, chunk.size)
                    index += chunk.size
                    if (total != null) {
                        _remainingSeconds.value = ((total - index).coerceAtLeast(0L) / sr).toInt()
                    }
                }
            } catch (e: Exception) {
                // Track sudah dilepas oleh stop(); keluar dengan aman.
            } finally {
                releaseIf(newTrack)
            }
        }
    }

    @Synchronized
    fun stop() {
        job?.cancel()
        job = null
        track?.let { releaseIf(it) }
    }

    /** Lepas hanya bila [owner] masih trek aktif, agar trek baru tidak ikut terhenti. */
    @Synchronized
    private fun releaseIf(owner: AudioTrack) {
        if (track !== owner) return
        track = null
        _playing.value = false
        _remainingSeconds.value = null
        runCatching { owner.stop() }
        owner.release()
    }

    private companion object {
        const val CHUNK_SIZE = 1024
    }
}
