package com.manifesta.app.data.ritual

enum class RitualPeriod { MORNING, EVENING }

data class RitualStep(
    val id: Long,
    val period: RitualPeriod,
    val text: String,
    val position: Int,
    /** Sudah dicentang untuk hari yang diamati. */
    val done: Boolean
)

object RitualRules {
    fun doneCount(steps: List<RitualStep>): Int = steps.count { it.done }

    fun isComplete(steps: List<RitualStep>): Boolean = steps.isNotEmpty() && steps.all { it.done }

    fun progress(steps: List<RitualStep>): Float =
        if (steps.isEmpty()) 0f else doneCount(steps).toFloat() / steps.size

    /** Pagi sampai sebelum pukul 15, selebihnya malam. */
    fun periodForHour(hour: Int): RitualPeriod =
        if (hour < 15) RitualPeriod.MORNING else RitualPeriod.EVENING
}
