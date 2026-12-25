package com.manifesta.app.data.habits

data class Habit(
    val id: Long,
    val name: String,
    val createdAt: Long,
    /** Hari (epoch day) saat kebiasaan ini dilakukan. */
    val doneDays: Set<Long>
)

data class HabitDay(val day: Long, val done: Boolean)

object HabitRules {
    fun isDoneToday(doneDays: Set<Long>, today: Long): Boolean = today in doneDays

    /** Hari berturut-turut yang selesai. Jika hari ini belum, hitung mundur dari kemarin. */
    fun currentStreak(doneDays: Set<Long>, today: Long): Int {
        var day = if (today in doneDays) today else today - 1
        var streak = 0
        while (day in doneDays) {
            streak++
            day--
        }
        return streak
    }

    fun longestStreak(doneDays: Set<Long>): Int {
        var best = 0
        var run = 0
        var previous: Long? = null
        for (day in doneDays.sorted()) {
            run = if (previous != null && day == previous + 1) run + 1 else 1
            if (run > best) best = run
            previous = day
        }
        return best
    }

    /** 7 hari terakhir, dari yang terlama sampai hari ini. */
    fun lastSevenDays(doneDays: Set<Long>, today: Long): List<HabitDay> =
        (6 downTo 0).map { back ->
            val day = today - back
            HabitDay(day, day in doneDays)
        }
}
