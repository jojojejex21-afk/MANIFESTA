package com.manifesta.app.data.mood

import com.manifesta.app.data.db.MoodDao
import com.manifesta.app.data.db.MoodEntryEntity
import com.manifesta.app.data.security.TextCipher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MoodRepository(
    private val dao: MoodDao,
    private val cipher: TextCipher,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    fun observeRecent(limit: Int = 200): Flow<List<MoodEntry>> =
        dao.observeRecent(limit)
            .map { list -> list.map { it.toDomain() } }
            .flowOn(dispatcher)

    suspend fun add(level: Int, note: String, now: Long = System.currentTimeMillis()): Long =
        withContext(dispatcher) {
            dao.insert(
                MoodEntryEntity(
                    level = level.coerceIn(MoodRules.MIN_LEVEL, MoodRules.MAX_LEVEL),
                    noteCipher = cipher.encrypt(note),
                    createdAt = now
                )
            )
        }

    suspend fun delete(id: Long) = withContext(dispatcher) { dao.deleteById(id) }

    private fun MoodEntryEntity.toDomain() = MoodEntry(
        id = id,
        level = level,
        note = runCatching { cipher.decrypt(noteCipher) }.getOrDefault(""),
        createdAt = createdAt
    )
}
