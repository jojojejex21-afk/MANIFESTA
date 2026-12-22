package com.manifesta.app.data.ritual

import com.manifesta.app.data.db.RitualDao
import com.manifesta.app.data.db.RitualLogEntity
import com.manifesta.app.data.db.RitualStepEntity
import com.manifesta.app.data.security.TextCipher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class RitualRepository(
    private val dao: RitualDao,
    private val cipher: TextCipher,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    /** Semua langkah (pagi dan malam) beserta status centang untuk [day]. */
    fun observeDay(day: Long): Flow<List<RitualStep>> =
        combine(dao.observeSteps(), dao.observeLogsForDay(day)) { steps, logs ->
            val doneIds = logs.map { it.stepId }.toSet()
            steps.mapNotNull { entity ->
                val period = RitualPeriod.entries.firstOrNull { it.name == entity.period }
                    ?: return@mapNotNull null
                RitualStep(
                    id = entity.id,
                    period = period,
                    text = runCatching { cipher.decrypt(entity.textCipher) }.getOrDefault(""),
                    position = entity.position,
                    done = entity.id in doneIds
                )
            }
        }.flowOn(dispatcher)

    /** Teks kosong diabaikan. Langkah baru ditaruh di akhir daftar periodenya. */
    suspend fun addStep(period: RitualPeriod, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        withContext(dispatcher) { insertAtEnd(period, clean) }
    }

    /** Menambah beberapa langkah sekaligus (untuk saran bawaan), mempertahankan urutan. */
    suspend fun addSteps(period: RitualPeriod, texts: List<String>) = withContext(dispatcher) {
        texts.map { it.trim() }.filter { it.isNotEmpty() }.forEach { insertAtEnd(period, it) }
    }

    suspend fun deleteStep(id: Long) = withContext(dispatcher) {
        dao.deleteLogsForStep(id)
        dao.deleteStep(id)
    }

    suspend fun setDone(stepId: Long, day: Long, done: Boolean) = withContext(dispatcher) {
        if (done) dao.insertLog(RitualLogEntity(stepId, day)) else dao.deleteLog(stepId, day)
    }

    private suspend fun insertAtEnd(period: RitualPeriod, text: String) {
        val position = dao.maxPosition(period.name) + 1
        dao.insertStep(
            RitualStepEntity(period = period.name, textCipher = cipher.encrypt(text), position = position)
        )
    }
}
