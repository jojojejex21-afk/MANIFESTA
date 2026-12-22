package com.manifesta.app.data.challenge

enum class ChallengeType(val id: String, val length: Int) {
    SEVEN("c7", 7),
    THIRTY("c30", 30)
}

/** [startDay] null = belum dimulai. [doneDays] berisi nomor hari 1..length yang selesai. */
data class ChallengeProgress(val startDay: Long?, val doneDays: Set<Int>)

object ChallengeRules {
    /** Hari ke-berapa sekarang (1..length). Setelah hari terakhir tetap length, supaya hari yang terlewat bisa disusul. */
    fun currentDay(startDay: Long, today: Long, length: Int): Int =
        (today - startDay + 1).toInt().coerceIn(1, length)

    /** Hari yang sudah tiba (atau terlewat) boleh ditandai selesai; hari mendatang belum. */
    fun canComplete(day: Int, currentDay: Int): Boolean = day in 1..currentDay

    fun isFinished(doneDays: Set<Int>, length: Int): Boolean =
        (1..length).all { it in doneDays }
}
