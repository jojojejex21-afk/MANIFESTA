package com.manifesta.app.data.reminders

import com.manifesta.app.data.db.ReminderDao
import com.manifesta.app.data.db.ReminderEntity
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.ZoneId

class ReminderRepository(
    private val dao: ReminderDao,
    private val scheduler: ReminderScheduler,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    /** Urut menurut jam dalam sehari. */
    fun observeAll(): Flow<List<Reminder>> =
        dao.observeAll()
            .map { list ->
                list.map { it.toDomain() }
                    .sortedWith(compareBy({ it.hour }, { it.minute }, { it.id }))
            }
            .flowOn(dispatcher)

    suspend fun get(id: Long): Reminder? = withContext(dispatcher) { dao.getById(id)?.toDomain() }

    /** id = 0 berarti baru. Mengembalikan id. Menjadwalkan jika aktif, membatalkan jika tidak. */
    suspend fun save(reminder: Reminder): Long = withContext(dispatcher) {
        val clean = reminder.copy(label = reminder.label.trim())
        val id = if (clean.id == 0L) {
            dao.insert(clean.toEntity().copy(id = 0))
        } else {
            dao.update(clean.toEntity())
            clean.id
        }
        apply(clean.copy(id = id))
        id
    }

    suspend fun setEnabled(id: Long, enabled: Boolean) = withContext(dispatcher) {
        val existing = dao.getById(id) ?: return@withContext
        val updated = existing.copy(enabled = enabled)
        dao.update(updated)
        apply(updated.toDomain())
    }

    suspend fun delete(id: Long) = withContext(dispatcher) {
        scheduler.cancel(id)
        dao.deleteById(id)
    }

    /**
     * Dipanggil penerima alarm setelah pengingat berbunyi. [firedBase] = waktu picu yang dijadwalkan.
     * Sekali saja: dinonaktifkan. Berulang: dijadwalkan lagi setelah waktu picu tadi.
     */
    suspend fun onFired(id: Long, firedBase: Long) = withContext(dispatcher) {
        val existing = dao.getById(id)
        if (existing == null) {
            scheduler.cancel(id)
            return@withContext
        }
        val reminder = existing.toDomain()
        if (!reminder.isRepeating) {
            dao.update(existing.copy(enabled = false, nextTriggerAt = 0L))
            scheduler.cancel(id)
        } else if (reminder.enabled) {
            val after = maxOf(clock(), firedBase) + 1_000
            val next = ReminderRules.nextTriggerMillis(reminder, after, zone)
            scheduler.schedule(reminder, next)
            dao.setNextTrigger(id, next)
        }
    }

    /** Menunda: berbunyi lagi [minutes] menit dari sekarang. Jadwal rutin tidak berubah. */
    suspend fun snooze(id: Long, minutes: Int = SNOOZE_MINUTES) = withContext(dispatcher) {
        val reminder = dao.getById(id)?.toDomain() ?: return@withContext
        scheduler.snooze(reminder, clock() + minutes * 60_000L)
    }

    /**
     * Memasang ulang semua yang aktif: saat aplikasi dibuka, setelah restart/pembaruan, dan saat
     * zona waktu atau jam berubah ([recompute] = true). Alarm yang terlewat saat HP mati dibunyikan
     * jika belum lewat [ReminderRules.MISSED_GRACE_MS]; selebihnya dilewati (berulang) atau
     * dinonaktifkan (sekali). Tundaan yang sedang berjalan hilang saat restart.
     */
    suspend fun rescheduleAll(recompute: Boolean = false) = withContext(dispatcher) {
        dao.getEnabled().map { it.toDomain() }.forEach { reminder ->
            val now = clock()
            when (ReminderRules.rescheduleAction(reminder, now, recompute)) {
                RescheduleAction.KEEP -> scheduler.schedule(reminder, reminder.nextTriggerAt)
                RescheduleAction.FIRE_SOON -> {
                    val at = now + ReminderRules.FIRE_SOON_DELAY_MS
                    scheduler.schedule(reminder, at)
                    dao.setNextTrigger(reminder.id, at)
                }
                RescheduleAction.NEXT_REGULAR -> apply(reminder)
                RescheduleAction.DISABLE -> {
                    dao.update(reminder.copy(enabled = false, nextTriggerAt = 0L).toEntity())
                    scheduler.cancel(reminder.id)
                }
            }
        }
    }

    companion object {
        const val SNOOZE_MINUTES = 10
    }

    private suspend fun apply(reminder: Reminder) {
        if (reminder.enabled) {
            val at = ReminderRules.nextTriggerMillis(reminder, clock(), zone)
            scheduler.schedule(reminder, at)
            dao.setNextTrigger(reminder.id, at)
        } else {
            scheduler.cancel(reminder.id)
            dao.setNextTrigger(reminder.id, 0L)
        }
    }

    private fun ReminderEntity.toDomain() = Reminder(
        id = id,
        label = label,
        kind = ReminderKind.entries.firstOrNull { it.name == kind } ?: ReminderKind.REMINDER,
        hour = hour,
        minute = minute,
        daysMask = daysMask,
        enabled = enabled,
        vibrate = vibrate,
        soundUri = soundUri,
        createdAt = createdAt,
        nextTriggerAt = nextTriggerAt
    )

    private fun Reminder.toEntity() = ReminderEntity(
        id = id,
        label = label,
        kind = kind.name,
        hour = hour,
        minute = minute,
        daysMask = daysMask,
        enabled = enabled,
        vibrate = vibrate,
        soundUri = soundUri,
        createdAt = createdAt,
        nextTriggerAt = nextTriggerAt
    )
}
