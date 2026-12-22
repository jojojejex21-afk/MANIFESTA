package com.manifesta.app.data.habits

import com.manifesta.app.data.db.HabitDao
import com.manifesta.app.data.db.HabitEntity
import com.manifesta.app.data.db.HabitLogEntity
import com.manifesta.app.data.security.TextCipher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class HabitRepository(
    private val dao: HabitDao,
    private val cipher: TextCipher,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    /** Urut dari yang dibuat paling awal. */
    fun observeHabits(): Flow<List<Habit>> =
        combine(dao.observeHabits(), dao.observeLogs()) { habits, logs ->
            val daysByHabit = logs.groupBy({ it.habitId }, { it.day })
            habits.map { entity ->
                Habit(
                    id = entity.id,
                    name = runCatching { cipher.decrypt(entity.nameCipher) }.getOrDefault(""),
                    createdAt = entity.createdAt,
                    doneDays = daysByHabit[entity.id].orEmpty().toSet()
                )
            }
        }.flowOn(dispatcher)

    /** Nama kosong diabaikan. */
    suspend fun add(name: String, now: Long = System.currentTimeMillis()): Long? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        return withContext(dispatcher) {
            dao.insertHabit(HabitEntity(nameCipher = cipher.encrypt(clean), createdAt = now))
        }
    }

    suspend fun rename(id: Long, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        withContext(dispatcher) {
            val existing = dao.getHabit(id) ?: return@withContext
            dao.updateHabit(existing.copy(nameCipher = cipher.encrypt(clean)))
        }
    }

    suspend fun delete(id: Long) = withContext(dispatcher) {
        dao.deleteLogsForHabit(id)
        dao.deleteHabit(id)
    }

    suspend fun setDone(habitId: Long, day: Long, done: Boolean) = withContext(dispatcher) {
        if (done) dao.insertLog(HabitLogEntity(habitId, day)) else dao.deleteLog(habitId, day)
    }
}
