package com.manifesta.app.data.method369

/** Metode 369: tulis 3x pagi, 6x siang, 9x malam. */
enum class Method369Slot(val target: Int) {
    MORNING(3),
    AFTERNOON(6),
    EVENING(9)
}

enum class DayStatus { NONE, PARTIAL, COMPLETE }

data class Method369Log(
    val dayEpoch: Long,
    val intention: String,
    val morning: Int,
    val afternoon: Int,
    val evening: Int
) {
    fun count(slot: Method369Slot): Int = when (slot) {
        Method369Slot.MORNING -> morning
        Method369Slot.AFTERNOON -> afternoon
        Method369Slot.EVENING -> evening
    }

    val total: Int get() = morning + afternoon + evening

    val isComplete: Boolean
        get() = Method369Slot.entries.all { count(it) >= it.target }

    val status: DayStatus
        get() = when {
            isComplete -> DayStatus.COMPLETE
            total > 0 -> DayStatus.PARTIAL
            else -> DayStatus.NONE
        }
}

data class DayEntry(val dayEpoch: Long, val status: DayStatus)

object Method369Rules {
    /** Rangkaian hari lengkap berturut-turut. Jika hari ini belum lengkap, hitung mundur dari kemarin. */
    fun currentStreak(logs: List<Method369Log>, today: Long): Int {
        val completeDays = logs.filter { it.isComplete }.map { it.dayEpoch }.toSet()
        var day = if (today in completeDays) today else today - 1
        var streak = 0
        while (day in completeDays) {
            streak++
            day--
        }
        return streak
    }

    /** 7 hari terakhir, dari yang terlama sampai hari ini. */
    fun lastSevenDays(logs: List<Method369Log>, today: Long): List<DayEntry> {
        val byDay = logs.associateBy { it.dayEpoch }
        return (6 downTo 0).map { back ->
            val day = today - back
            DayEntry(day, byDay[day]?.status ?: DayStatus.NONE)
        }
    }
}
