package com.manifesta.app.data.goals

import com.manifesta.app.data.db.GoalDao
import com.manifesta.app.data.db.GoalEntity
import com.manifesta.app.data.db.GoalMilestoneEntity
import com.manifesta.app.data.security.TextCipher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class GoalRepository(
    private val dao: GoalDao,
    private val cipher: TextCipher,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    /** Tujuan aktif dulu (terbaru di atas), lalu yang sudah tercapai. */
    fun observeGoals(): Flow<List<Goal>> =
        combine(dao.observeGoals(), dao.observeMilestones()) { goals, milestones ->
            val byGoal = milestones.groupBy { it.goalId }
            goals.map { it.toDomain(byGoal[it.id].orEmpty()) }
                .sortedWith(compareBy<Goal> { it.isAchieved }.thenByDescending { it.createdAt })
        }.flowOn(dispatcher)

    fun observeGoal(id: Long): Flow<Goal?> =
        observeGoals().map { list -> list.firstOrNull { it.id == id } }

    suspend fun get(id: Long): Goal? = withContext(dispatcher) {
        val entity = dao.getGoal(id) ?: return@withContext null
        val milestones = dao.observeMilestonesOnce(id)
        entity.toDomain(milestones)
    }

    suspend fun add(
        title: String,
        note: String,
        targetDay: Long?,
        steps: List<String>,
        now: Long = System.currentTimeMillis()
    ): Long = withContext(dispatcher) {
        val id = dao.insertGoal(
            GoalEntity(
                titleCipher = cipher.encrypt(title),
                noteCipher = cipher.encrypt(note),
                targetDay = targetDay,
                createdAt = now,
                completedAt = null
            )
        )
        if (steps.isNotEmpty()) {
            dao.insertMilestones(
                steps.mapIndexed { index, text ->
                    GoalMilestoneEntity(
                        goalId = id,
                        textCipher = cipher.encrypt(text),
                        done = false,
                        position = index
                    )
                }
            )
        }
        id
    }

    suspend fun update(id: Long, title: String, note: String, targetDay: Long?) =
        withContext(dispatcher) {
            val existing = dao.getGoal(id) ?: return@withContext
            dao.updateGoal(
                existing.copy(
                    titleCipher = cipher.encrypt(title),
                    noteCipher = cipher.encrypt(note),
                    targetDay = targetDay
                )
            )
        }

    suspend fun setAchieved(id: Long, achieved: Boolean, now: Long = System.currentTimeMillis()) =
        withContext(dispatcher) {
            val existing = dao.getGoal(id) ?: return@withContext
            dao.updateGoal(existing.copy(completedAt = if (achieved) now else null))
        }

    suspend fun delete(id: Long) = withContext(dispatcher) { dao.deleteGoal(id) }

    suspend fun addMilestone(goalId: Long, text: String) = withContext(dispatcher) {
        val position = dao.maxPosition(goalId) + 1
        dao.insertMilestone(
            GoalMilestoneEntity(
                goalId = goalId,
                textCipher = cipher.encrypt(text),
                done = false,
                position = position
            )
        )
    }

    suspend fun setMilestoneDone(id: Long, done: Boolean) =
        withContext(dispatcher) { dao.setMilestoneDone(id, done) }

    suspend fun deleteMilestone(id: Long) = withContext(dispatcher) { dao.deleteMilestone(id) }

    private fun GoalEntity.toDomain(milestones: List<GoalMilestoneEntity>) = Goal(
        id = id,
        title = decryptOrEmpty(titleCipher),
        note = decryptOrEmpty(noteCipher),
        targetDay = targetDay,
        createdAt = createdAt,
        completedAt = completedAt,
        milestones = milestones.map { Milestone(it.id, decryptOrEmpty(it.textCipher), it.done) }
    )

    private fun decryptOrEmpty(value: String): String =
        runCatching { cipher.decrypt(value) }.getOrDefault("")
}
