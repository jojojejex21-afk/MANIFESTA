package com.manifesta.app.data.breathing

import org.junit.Assert.assertEquals
import org.junit.Test

class BreathingEngineTest {
    @Test
    fun cycleLengthsAddUp() {
        assertEquals(16, BreathingPattern.BOX.cycleSeconds)
        assertEquals(19, BreathingPattern.RELAX_478.cycleSeconds)
        assertEquals(10, BreathingPattern.CALM.cycleSeconds)
    }

    @Test
    fun startsWithInhaleAndCountsDown() {
        val start = BreathingEngine.stateAt(BreathingPattern.BOX, 0)
        assertEquals(BreathPhaseType.INHALE, start.type)
        assertEquals(4, start.secondsLeft)
        assertEquals(0f, start.progress, 0f)

        val late = BreathingEngine.stateAt(BreathingPattern.BOX, 3_500)
        assertEquals(BreathPhaseType.INHALE, late.type)
        assertEquals(1, late.secondsLeft)
    }

    @Test
    fun movesThroughPhasesAndWrapsToNextCycle() {
        assertEquals(BreathPhaseType.HOLD_FULL, BreathingEngine.stateAt(BreathingPattern.BOX, 4_000).type)
        assertEquals(BreathPhaseType.EXHALE, BreathingEngine.stateAt(BreathingPattern.BOX, 8_000).type)
        assertEquals(BreathPhaseType.HOLD_EMPTY, BreathingEngine.stateAt(BreathingPattern.BOX, 12_000).type)
        val next = BreathingEngine.stateAt(BreathingPattern.BOX, 16_000)
        assertEquals(BreathPhaseType.INHALE, next.type)
        assertEquals(1, next.cycle)
    }

    @Test
    fun pattern478ExhalesAfterElevenSeconds() {
        assertEquals(BreathPhaseType.EXHALE, BreathingEngine.stateAt(BreathingPattern.RELAX_478, 11_000).type)
    }

    @Test
    fun negativeElapsedIsTreatedAsZero() {
        assertEquals(0, BreathingEngine.stateAt(BreathingPattern.CALM, -50).cycle)
    }

    @Test
    fun scaleGrowsOnInhaleAndShrinksOnExhale() {
        assertEquals(0.5f, BreathingEngine.scaleFor(BreathPhaseType.INHALE, 0f), 0.001f)
        assertEquals(1f, BreathingEngine.scaleFor(BreathPhaseType.INHALE, 1f), 0.001f)
        assertEquals(1f, BreathingEngine.scaleFor(BreathPhaseType.HOLD_FULL, 0.4f), 0.001f)
        assertEquals(0.5f, BreathingEngine.scaleFor(BreathPhaseType.EXHALE, 1f), 0.001f)
        assertEquals(0.5f, BreathingEngine.scaleFor(BreathPhaseType.HOLD_EMPTY, 0.4f), 0.001f)
    }
}
