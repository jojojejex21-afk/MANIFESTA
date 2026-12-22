package com.manifesta.app.data.challenge

import com.manifesta.app.data.db.ChallengeDao
import com.manifesta.app.data.db.ChallengeDayEntity
import com.manifesta.app.data.db.ChallengeRunEntity
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class ChallengeRepository(
    private val dao: ChallengeDao,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    fun observeProgress(type: ChallengeType): Flow<ChallengeProgress> =
        combine(dao.observeRun(type.id), dao.observeDays(type.id)) { run, days ->
            ChallengeProgress(run?.startDay, days.map { it.day }.toSet())
        }.flowOn(dispatcher)

    /** Memulai (atau memulai ulang) tantangan mulai [today]; progres lama dihapus. */
    suspend fun start(type: ChallengeType, today: Long) = withContext(dispatcher) {
        dao.clearDays(type.id)
        dao.upsertRun(ChallengeRunEntity(type.id, today))
    }

    /** Hari mendatang atau di luar rentang diabaikan. */
    suspend fun setDayDone(
        type: ChallengeType,
        day: Int,
        done: Boolean,
        today: Long,
        now: Long = System.currentTimeMillis()
    ) = withContext(dispatcher) {
        val run = dao.getRun(type.id) ?: return@withContext
        val current = ChallengeRules.currentDay(run.startDay, today, type.length)
        if (!ChallengeRules.canComplete(day, current)) return@withContext
        if (done) dao.insertDay(ChallengeDayEntity(type.id, day, now)) else dao.deleteDay(type.id, day)
    }

    suspend fun reset(type: ChallengeType) = withContext(dispatcher) {
        dao.clearDays(type.id)
        dao.deleteRun(type.id)
    }
}
