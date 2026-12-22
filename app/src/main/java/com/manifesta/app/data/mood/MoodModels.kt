package com.manifesta.app.data.mood

import java.time.Instant
import java.time.ZoneId

data class MoodEntry(val id: Long, val level: Int, val note: String, val createdAt: Long)

data class MoodDay(val dayEpoch: Long, val average: Float?)

object MoodRules {
    const val MIN_LEVEL = 1
    const val MAX_LEVEL = 5

    fun dayOf(timestamp: Long, zone: ZoneId): Long =
        Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate().toEpochDay()

    /** Rata-rata suasana hati per hari untuk 7 hari terakhir, dari yang terlama sampai hari ini. */
    fun lastSevenDays(entries: List<MoodEntry>, today: Long, zone: ZoneId): List<MoodDay> {
        val byDay = entries.groupBy { dayOf(it.createdAt, zone) }
        return (6 downTo 0).map { back ->
            val day = today - back
            MoodDay(day, byDay[day]?.map { it.level }?.average()?.toFloat())
        }
    }
}
