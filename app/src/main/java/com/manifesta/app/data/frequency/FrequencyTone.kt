package com.manifesta.app.data.frequency

import androidx.annotation.StringRes
import com.manifesta.app.R
import kotlin.math.PI
import kotlin.math.sin

/**
 * Frekuensi yang ditawarkan. Manfaat yang ditulis adalah keyakinan populer atau tujuan penggunaan,
 * bukan klaim medis; teksnya ada di strings.xml (freq_benefit_*).
 */
enum class FrequencyPreset(val hz: Double, @StringRes val benefitRes: Int) {
    HZ_136_1(136.1, R.string.freq_benefit_136),
    HZ_174(174.0, R.string.freq_benefit_174),
    HZ_285(285.0, R.string.freq_benefit_285),
    HZ_396(396.0, R.string.freq_benefit_396),
    HZ_417(417.0, R.string.freq_benefit_417),
    HZ_432(432.0, R.string.freq_benefit_432),
    HZ_528(528.0, R.string.freq_benefit_528),
    HZ_639(639.0, R.string.freq_benefit_639),
    HZ_741(741.0, R.string.freq_benefit_741),
    HZ_852(852.0, R.string.freq_benefit_852),
    HZ_963(963.0, R.string.freq_benefit_963);

    /** Label ringkas, misalnya "528 Hz" atau "136,1 Hz" (mengikuti pemisah desimal bahasa). */
    fun label(): String =
        if (hz % 1.0 == 0.0) "${hz.toInt()} Hz" else "%.1f Hz".format(hz)
}

/** Pembangkit gelombang sinus murni. Semua fungsinya murni (tanpa efek samping) agar mudah diuji. */
object ToneGenerator {
    const val SAMPLE_RATE = 44100

    /** Durasi transisi halus (fade) di awal dan akhir agar tidak terdengar "klik". */
    const val FADE_SECONDS = 0.3

    private val fadeSamples: Long = (FADE_SECONDS * SAMPLE_RATE).toLong()

    /** Nilai sampel 16-bit pada indeks [index] (indeks absolut agar fase tetap kontinu). */
    fun sampleValue(index: Long, hz: Double, sampleRate: Int, gain: Double): Short {
        val t = index.toDouble() / sampleRate
        val value = sin(2.0 * PI * hz * t) * gain * Short.MAX_VALUE
        return value.toInt().coerceIn(-32768, 32767).toShort()
    }

    /**
     * Penguatan 0..1: naik halus di awal, turun halus di akhir bila ada batas [totalSamples].
     * Di luar batas hasilnya 0.
     */
    fun fadeGain(index: Long, totalSamples: Long?): Double {
        if (index < 0) return 0.0
        val fadeIn = (index.toDouble() / fadeSamples).coerceAtMost(1.0)
        if (totalSamples == null) return fadeIn
        val remaining = totalSamples - index
        if (remaining <= 0) return 0.0
        val fadeOut = (remaining.toDouble() / fadeSamples).coerceAtMost(1.0)
        return minOf(fadeIn, fadeOut)
    }
}
