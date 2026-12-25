package com.manifesta.app.data.calendar

import java.time.DayOfWeek
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/** Jumlah aktivitas per jenis pada satu hari. Hanya hitungan, tidak ada isi catatan. */
data class DayActivity(
    val habits: Int = 0,
    val ritual: Int = 0,
    val method369: Int = 0,
    val mood: Int = 0,
    val journal: Int = 0
) {
    /** Banyaknya jenis aktivitas yang muncul hari itu (0..5). */
    val kinds: Int get() = listOf(habits, ritual, method369, mood, journal).count { it > 0 }
    val isEmpty: Boolean get() = kinds == 0
}

object ActivityRules {
    fun dayOf(timestamp: Long, zone: ZoneId): Long =
        Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate().toEpochDay()

    /**
     * Menggabungkan aktivitas dari semua sumber menjadi peta hari (epoch day) ke [DayActivity].
     * [method369] = jumlah tulisan 369 per hari; sumber lain berupa daftar kejadian.
     */
    fun merge(
        habitDays: List<Long>,
        ritualDays: List<Long>,
        method369: Map<Long, Int>,
        moodTimes: List<Long>,
        journalTimes: List<Long>,
        zone: ZoneId
    ): Map<Long, DayActivity> {
        val result = mutableMapOf<Long, DayActivity>()
        fun update(day: Long, change: (DayActivity) -> DayActivity) {
            result[day] = change(result[day] ?: DayActivity())
        }
        habitDays.forEach { day -> update(day) { it.copy(habits = it.habits + 1) } }
        ritualDays.forEach { day -> update(day) { it.copy(ritual = it.ritual + 1) } }
        method369.forEach { (day, count) ->
            if (count > 0) update(day) { it.copy(method369 = it.method369 + count) }
        }
        moodTimes.forEach { time -> update(dayOf(time, zone)) { it.copy(mood = it.mood + 1) } }
        journalTimes.forEach { time -> update(dayOf(time, zone)) { it.copy(journal = it.journal + 1) } }
        return result
    }
}

object CalendarRules {
    /**
     * Sel kalender sebulan: null = kotak kosong (sebelum tanggal 1 / setelah akhir bulan),
     * selain itu epoch day. Panjang selalu kelipatan 7.
     */
    fun monthGrid(month: YearMonth, firstDayOfWeek: DayOfWeek): List<Long?> {
        val offset = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + 7) % 7
        val days = (1..month.lengthOfMonth()).map { month.atDay(it).toEpochDay() }
        val cells = List<Long?>(offset) { null } + days
        val padding = (7 - cells.size % 7) % 7
        return cells + List<Long?>(padding) { null }
    }

    /** 0 = tidak ada aktivitas, 1..3 = makin banyak jenis aktivitas. */
    fun intensity(kinds: Int): Int = when {
        kinds <= 0 -> 0
        kinds == 1 -> 1
        kinds == 2 -> 2
        else -> 3
    }

    fun activeDays(month: YearMonth, activity: Map<Long, DayActivity>): Int =
        (1..month.lengthOfMonth()).count { day ->
            activity[month.atDay(day).toEpochDay()]?.isEmpty == false
        }
}
