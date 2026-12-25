package com.manifesta.app.data.breathing

import kotlin.math.ceil

enum class BreathPhaseType { INHALE, HOLD_FULL, EXHALE, HOLD_EMPTY }

data class BreathPhase(val type: BreathPhaseType, val seconds: Int)

enum class BreathingPattern(val phases: List<BreathPhase>) {
    BOX(
        listOf(
            BreathPhase(BreathPhaseType.INHALE, 4),
            BreathPhase(BreathPhaseType.HOLD_FULL, 4),
            BreathPhase(BreathPhaseType.EXHALE, 4),
            BreathPhase(BreathPhaseType.HOLD_EMPTY, 4)
        )
    ),
    RELAX_478(
        listOf(
            BreathPhase(BreathPhaseType.INHALE, 4),
            BreathPhase(BreathPhaseType.HOLD_FULL, 7),
            BreathPhase(BreathPhaseType.EXHALE, 8)
        )
    ),
    CALM(
        listOf(
            BreathPhase(BreathPhaseType.INHALE, 4),
            BreathPhase(BreathPhaseType.EXHALE, 6)
        )
    );

    val cycleSeconds: Int get() = phases.sumOf { it.seconds }
}

data class BreathState(
    val type: BreathPhaseType,
    val secondsLeft: Int,
    /** 0..1 di dalam fase saat ini. */
    val progress: Float,
    /** Siklus yang sedang berjalan, mulai dari 0. */
    val cycle: Int
)

object BreathingEngine {
    const val MIN_SCALE = 0.5f

    fun stateAt(pattern: BreathingPattern, elapsedMillis: Long): BreathState {
        val elapsed = elapsedMillis.coerceAtLeast(0L)
        val cycleMillis = pattern.cycleSeconds * 1000L
        val cycle = (elapsed / cycleMillis).toInt()
        var inCycle = elapsed % cycleMillis
        for (phase in pattern.phases) {
            val phaseMillis = phase.seconds * 1000L
            if (inCycle < phaseMillis) {
                return BreathState(
                    type = phase.type,
                    secondsLeft = ceil((phaseMillis - inCycle) / 1000.0).toInt(),
                    progress = inCycle.toFloat() / phaseMillis,
                    cycle = cycle
                )
            }
            inCycle -= phaseMillis
        }
        val first = pattern.phases.first()
        return BreathState(first.type, first.seconds, 0f, cycle)
    }

    /** Ukuran lingkaran: membesar saat tarik napas, mengecil saat hembus. */
    fun scaleFor(type: BreathPhaseType, progress: Float): Float = when (type) {
        BreathPhaseType.INHALE -> MIN_SCALE + (1f - MIN_SCALE) * progress
        BreathPhaseType.HOLD_FULL -> 1f
        BreathPhaseType.EXHALE -> 1f - (1f - MIN_SCALE) * progress
        BreathPhaseType.HOLD_EMPTY -> MIN_SCALE
    }
}
