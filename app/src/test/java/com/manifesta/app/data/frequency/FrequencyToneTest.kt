package com.manifesta.app.data.frequency

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FrequencyToneTest {

    @Test
    fun sampleAtStartIsZero() {
        assertEquals(0, ToneGenerator.sampleValue(0, 528.0, 44100, 1.0).toInt())
    }

    @Test
    fun quarterPeriodReachesPeak() {
        // 441 Hz pada 44100 Hz punya periode 100 sampel; seperempat periode = puncak.
        val peak = ToneGenerator.sampleValue(25, 441.0, 44100, 1.0).toInt()
        assertTrue("puncak terlalu rendah: $peak", peak >= 32760)
    }

    @Test
    fun gainIsZeroAtEndAndOneInMiddle() {
        val total = 44100L * 60
        assertEquals(0.0, ToneGenerator.fadeGain(total, total), 1e-9)
        assertEquals(1.0, ToneGenerator.fadeGain(total / 2, total), 1e-9)
    }

    @Test
    fun gainFadesInAtStart() {
        assertEquals(0.0, ToneGenerator.fadeGain(0, null), 1e-9)
        assertTrue(ToneGenerator.fadeGain(100, null) < 1.0)
    }

    @Test
    fun unlimitedPlaybackNeverFadesOut() {
        assertEquals(1.0, ToneGenerator.fadeGain(10_000_000L, null), 1e-9)
    }

    @Test
    fun presetsAreAscending() {
        val hz = FrequencyPreset.entries.map { it.hz }
        assertEquals(hz.sorted(), hz)
    }

    @Test
    fun presetFrequenciesAreUnique() {
        val hz = FrequencyPreset.entries.map { it.hz }
        assertEquals(hz.size, hz.toSet().size)
    }
}
