package com.manifesta.app.data.reminders

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

enum class ReminderKind { REMINDER, ALARM }

data class Reminder(
    val id: Long,
    val label: String,
    val kind: ReminderKind,
    val hour: Int,
    val minute: Int,
    /** Bit 0 = Senin ... bit 6 = Minggu; 0 = sekali saja. */
    val daysMask: Int,
    val enabled: Boolean,
    val vibrate: Boolean,
    val soundUri: String?,
    val createdAt: Long,
    /** Picu terjadwal berikutnya (epoch ms); 0 = belum/tidak terjadwal. */
    val nextTriggerAt: Long = 0L
) {
    val isRepeating: Boolean get() = daysMask != 0
}

enum class RescheduleAction {
    /** Pertahankan waktu picu yang sudah tersimpan (masih di masa depan). */
    KEEP,

    /** Terlewat belum lama (mis. HP mati): bunyikan sebentar lagi. */
    FIRE_SOON,

    /** Hitung picu berikutnya dari sekarang. */
    NEXT_REGULAR,

    /** Sekali-pakai yang terlewat terlalu lama: nonaktifkan. */
    DISABLE
}

object ReminderRules {
    const val ALL_DAYS = 127

    /** Alarm yang terlewat sampai segini lama masih dibunyikan setelah HP menyala. */
    const val MISSED_GRACE_MS = 15 * 60_000L
    const val FIRE_SOON_DELAY_MS = 5_000L

    /**
     * Keputusan saat jadwal dipasang ulang (setelah restart, pembaruan aplikasi, atau aplikasi dibuka).
     * [recompute] = true untuk perubahan zona waktu/jam: waktu tersimpan tidak lagi bisa dipercaya.
     */
    fun rescheduleAction(
        reminder: Reminder,
        now: Long,
        recompute: Boolean,
        graceMillis: Long = MISSED_GRACE_MS
    ): RescheduleAction {
        val stored = reminder.nextTriggerAt
        return when {
            recompute || stored <= 0L -> RescheduleAction.NEXT_REGULAR
            stored > now -> RescheduleAction.KEEP
            now - stored <= graceMillis -> RescheduleAction.FIRE_SOON
            reminder.isRepeating -> RescheduleAction.NEXT_REGULAR
            else -> RescheduleAction.DISABLE
        }
    }

    fun maskOf(days: Set<DayOfWeek>): Int =
        days.fold(0) { acc, day -> acc or (1 shl (day.value - 1)) }

    fun daysOf(mask: Int): Set<DayOfWeek> =
        DayOfWeek.entries.filter { mask and (1 shl (it.value - 1)) != 0 }.toSet()

    fun toggleDay(mask: Int, day: DayOfWeek): Int = mask xor (1 shl (day.value - 1))

    /** Waktu picu berikutnya yang benar-benar setelah [after]. daysMask 0 = sekali: hari ini atau besok. */
    fun nextTrigger(hour: Int, minute: Int, daysMask: Int, after: ZonedDateTime): ZonedDateTime {
        val time = LocalTime.of(hour, minute)
        for (offset in 0..7) {
            val date = after.toLocalDate().plusDays(offset.toLong())
            val allowed = daysMask == 0 || (daysMask and (1 shl (date.dayOfWeek.value - 1))) != 0
            if (!allowed) continue
            val candidate = ZonedDateTime.of(date, time, after.zone)
            if (candidate.isAfter(after)) return candidate
        }
        return ZonedDateTime.of(after.toLocalDate().plusDays(1), time, after.zone)
    }

    fun nextTriggerMillis(reminder: Reminder, afterMillis: Long, zone: ZoneId): Long =
        nextTrigger(
            reminder.hour,
            reminder.minute,
            reminder.daysMask,
            ZonedDateTime.ofInstant(Instant.ofEpochMilli(afterMillis), zone)
        ).toInstant().toEpochMilli()
}
