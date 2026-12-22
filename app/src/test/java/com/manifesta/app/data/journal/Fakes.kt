package com.manifesta.app.data.journal

import com.manifesta.app.data.db.AffirmationFavoriteDao
import com.manifesta.app.data.db.ChallengeDao
import com.manifesta.app.data.db.ChallengeDayEntity
import com.manifesta.app.data.db.ChallengeRunEntity
import com.manifesta.app.data.db.AffirmationFavoriteEntity
import com.manifesta.app.data.db.GoalDao
import com.manifesta.app.data.db.HabitDao
import com.manifesta.app.data.db.HabitEntity
import com.manifesta.app.data.db.HabitLogEntity
import com.manifesta.app.data.db.GoalEntity
import com.manifesta.app.data.db.GoalMilestoneEntity
import com.manifesta.app.data.db.JournalDao
import com.manifesta.app.data.db.JournalEntryEntity
import com.manifesta.app.data.db.Method369Dao
import com.manifesta.app.data.db.MoodDao
import com.manifesta.app.data.db.ReminderDao
import com.manifesta.app.data.db.ReminderEntity
import com.manifesta.app.data.db.RitualDao
import com.manifesta.app.data.db.RitualLogEntity
import com.manifesta.app.data.db.RitualStepEntity
import com.manifesta.app.data.db.MoodEntryEntity
import com.manifesta.app.data.db.Method369Entity
import com.manifesta.app.data.security.TextCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeCipher : TextCipher {
    override fun encrypt(plain: String) = "enc:" + plain.reversed()
    override fun decrypt(cipherText: String) = cipherText.removePrefix("enc:").reversed()
}

internal class FakeJournalDao : JournalDao {
    private val state = MutableStateFlow<List<JournalEntryEntity>>(emptyList())
    private var nextId = 1L
    val raw: List<JournalEntryEntity> get() = state.value

    override fun observeByType(type: String): Flow<List<JournalEntryEntity>> =
        state.map { list -> list.filter { it.type == type }.sortedByDescending { it.createdAt } }

    override fun observeAll(): Flow<List<JournalEntryEntity>> = state

    override suspend fun getById(id: Long) = state.value.firstOrNull { it.id == id }

    override suspend fun insert(entry: JournalEntryEntity): Long {
        val id = nextId++
        state.value = state.value + entry.copy(id = id)
        return id
    }

    override suspend fun update(entry: JournalEntryEntity) {
        state.value = state.value.map { if (it.id == entry.id) entry else it }
    }

    override suspend fun setNextTrigger(id: Long, at: Long) {
        state.value = state.value.map { if (it.id == id) it.copy(nextTriggerAt = at) else it }
    }

    override suspend fun deleteById(id: Long) {
        state.value = state.value.filterNot { it.id == id }
    }
}

internal class FakeMethod369Dao : Method369Dao {
    private val state = MutableStateFlow<List<Method369Entity>>(emptyList())
    val raw: List<Method369Entity> get() = state.value

    override fun observeRecent(limit: Int): Flow<List<Method369Entity>> =
        state.map { list -> list.sortedByDescending { it.dayEpoch }.take(limit) }

    override suspend fun getDay(day: Long) = state.value.firstOrNull { it.dayEpoch == day }

    override suspend fun getLatest() = state.value.maxByOrNull { it.dayEpoch }

    override suspend fun upsert(entity: Method369Entity) {
        state.value = state.value.filterNot { it.dayEpoch == entity.dayEpoch } + entity
    }
}

internal class FakeFavoriteDao : AffirmationFavoriteDao {
    private val state = MutableStateFlow<List<AffirmationFavoriteEntity>>(emptyList())

    override fun observeAll(): Flow<List<AffirmationFavoriteEntity>> =
        state.map { list -> list.sortedByDescending { it.addedAt } }

    override suspend fun count(id: String) = state.value.count { it.affirmationId == id }

    override suspend fun insert(entity: AffirmationFavoriteEntity) {
        if (state.value.none { it.affirmationId == entity.affirmationId }) {
            state.value = state.value + entity
        }
    }

    override suspend fun delete(id: String) {
        state.value = state.value.filterNot { it.affirmationId == id }
    }
}

internal class FakeGoalDao : GoalDao {
    private val goals = MutableStateFlow<List<GoalEntity>>(emptyList())
    private val milestones = MutableStateFlow<List<GoalMilestoneEntity>>(emptyList())
    private var nextGoalId = 1L
    private var nextMilestoneId = 1L
    val rawGoals: List<GoalEntity> get() = goals.value
    val rawMilestones: List<GoalMilestoneEntity> get() = milestones.value

    override fun observeGoals(): Flow<List<GoalEntity>> = goals

    override fun observeMilestones(): Flow<List<GoalMilestoneEntity>> =
        milestones.map { list -> list.sortedWith(compareBy({ it.position }, { it.id })) }

    override suspend fun observeMilestonesOnce(goalId: Long) =
        milestones.value.filter { it.goalId == goalId }.sortedWith(compareBy({ it.position }, { it.id }))

    override suspend fun getGoal(id: Long) = goals.value.firstOrNull { it.id == id }

    override suspend fun insertGoal(goal: GoalEntity): Long {
        val id = nextGoalId++
        goals.value = goals.value + goal.copy(id = id)
        return id
    }

    override suspend fun updateGoal(goal: GoalEntity) {
        goals.value = goals.value.map { if (it.id == goal.id) goal else it }
    }

    override suspend fun deleteGoal(id: Long) {
        goals.value = goals.value.filterNot { it.id == id }
        milestones.value = milestones.value.filterNot { it.goalId == id } // meniru ON DELETE CASCADE
    }

    override suspend fun insertMilestones(items: List<GoalMilestoneEntity>) {
        items.forEach { insertMilestone(it) }
    }

    override suspend fun insertMilestone(item: GoalMilestoneEntity): Long {
        val id = nextMilestoneId++
        milestones.value = milestones.value + item.copy(id = id)
        return id
    }

    override suspend fun setMilestoneDone(id: Long, done: Boolean) {
        milestones.value = milestones.value.map { if (it.id == id) it.copy(done = done) else it }
    }

    override suspend fun deleteMilestone(id: Long) {
        milestones.value = milestones.value.filterNot { it.id == id }
    }

    override suspend fun maxPosition(goalId: Long) =
        milestones.value.filter { it.goalId == goalId }.maxOfOrNull { it.position } ?: -1
}

internal class FakeMoodDao : MoodDao {
    private val state = MutableStateFlow<List<MoodEntryEntity>>(emptyList())
    private var nextId = 1L
    val raw: List<MoodEntryEntity> get() = state.value

    override fun observeRecent(limit: Int): Flow<List<MoodEntryEntity>> =
        state.map { list -> list.sortedWith(compareByDescending<MoodEntryEntity> { it.createdAt }.thenByDescending { it.id }).take(limit) }

    override suspend fun insert(entry: MoodEntryEntity): Long {
        val id = nextId++
        state.value = state.value + entry.copy(id = id)
        return id
    }

    override suspend fun setNextTrigger(id: Long, at: Long) {
        state.value = state.value.map { if (it.id == id) it.copy(nextTriggerAt = at) else it }
    }

    override suspend fun deleteById(id: Long) {
        state.value = state.value.filterNot { it.id == id }
    }
}

internal class FakeChallengeDao : ChallengeDao {
    private val runs = MutableStateFlow<List<ChallengeRunEntity>>(emptyList())
    private val days = MutableStateFlow<List<ChallengeDayEntity>>(emptyList())
    val rawDays: List<ChallengeDayEntity> get() = days.value

    override fun observeRun(id: String): Flow<ChallengeRunEntity?> =
        runs.map { list -> list.firstOrNull { it.challengeId == id } }

    override fun observeDays(id: String): Flow<List<ChallengeDayEntity>> =
        days.map { list -> list.filter { it.challengeId == id } }

    override suspend fun getRun(id: String) = runs.value.firstOrNull { it.challengeId == id }

    override suspend fun upsertRun(run: ChallengeRunEntity) {
        runs.value = runs.value.filterNot { it.challengeId == run.challengeId } + run
    }

    override suspend fun insertDay(day: ChallengeDayEntity) {
        if (days.value.none { it.challengeId == day.challengeId && it.day == day.day }) {
            days.value = days.value + day
        }
    }

    override suspend fun deleteDay(id: String, day: Int) {
        days.value = days.value.filterNot { it.challengeId == id && it.day == day }
    }

    override suspend fun clearDays(id: String) {
        days.value = days.value.filterNot { it.challengeId == id }
    }

    override suspend fun deleteRun(id: String) {
        runs.value = runs.value.filterNot { it.challengeId == id }
    }
}

internal class FakeHabitDao : HabitDao {
    private val habits = MutableStateFlow<List<HabitEntity>>(emptyList())
    private val logs = MutableStateFlow<List<HabitLogEntity>>(emptyList())
    private var nextId = 1L
    val rawHabits: List<HabitEntity> get() = habits.value
    val rawLogs: List<HabitLogEntity> get() = logs.value

    override fun observeHabits(): Flow<List<HabitEntity>> =
        habits.map { list -> list.sortedWith(compareBy({ it.createdAt }, { it.id })) }

    override fun observeLogs(): Flow<List<HabitLogEntity>> = logs

    override suspend fun getHabit(id: Long) = habits.value.firstOrNull { it.id == id }

    override suspend fun insertHabit(habit: HabitEntity): Long {
        val id = nextId++
        habits.value = habits.value + habit.copy(id = id)
        return id
    }

    override suspend fun updateHabit(habit: HabitEntity) {
        habits.value = habits.value.map { if (it.id == habit.id) habit else it }
    }

    override suspend fun deleteHabit(id: Long) {
        habits.value = habits.value.filterNot { it.id == id }
    }

    override suspend fun deleteLogsForHabit(id: Long) {
        logs.value = logs.value.filterNot { it.habitId == id }
    }

    override suspend fun insertLog(log: HabitLogEntity) {
        if (logs.value.none { it.habitId == log.habitId && it.day == log.day }) logs.value = logs.value + log
    }

    override suspend fun deleteLog(habitId: Long, day: Long) {
        logs.value = logs.value.filterNot { it.habitId == habitId && it.day == day }
    }
}

internal class FakeRitualDao : RitualDao {
    private val steps = MutableStateFlow<List<RitualStepEntity>>(emptyList())
    private val logs = MutableStateFlow<List<RitualLogEntity>>(emptyList())
    private var nextId = 1L
    val rawSteps: List<RitualStepEntity> get() = steps.value
    val rawLogs: List<RitualLogEntity> get() = logs.value

    override fun observeSteps(): Flow<List<RitualStepEntity>> =
        steps.map { list -> list.sortedWith(compareBy({ it.position }, { it.id })) }

    override fun observeAllLogs(): Flow<List<RitualLogEntity>> = logs

    override fun observeLogsForDay(day: Long): Flow<List<RitualLogEntity>> =
        logs.map { list -> list.filter { it.day == day } }

    override suspend fun insertStep(step: RitualStepEntity): Long {
        val id = nextId++
        steps.value = steps.value + step.copy(id = id)
        return id
    }

    override suspend fun maxPosition(period: String) =
        steps.value.filter { it.period == period }.maxOfOrNull { it.position } ?: -1

    override suspend fun deleteStep(id: Long) {
        steps.value = steps.value.filterNot { it.id == id }
    }

    override suspend fun deleteLogsForStep(stepId: Long) {
        logs.value = logs.value.filterNot { it.stepId == stepId }
    }

    override suspend fun insertLog(log: RitualLogEntity) {
        if (logs.value.none { it.stepId == log.stepId && it.day == log.day }) logs.value = logs.value + log
    }

    override suspend fun deleteLog(stepId: Long, day: Long) {
        logs.value = logs.value.filterNot { it.stepId == stepId && it.day == day }
    }
}

internal class FakeReminderDao : ReminderDao {
    private val state = MutableStateFlow<List<ReminderEntity>>(emptyList())
    private var nextId = 1L
    val raw: List<ReminderEntity> get() = state.value

    override fun observeAll(): Flow<List<ReminderEntity>> = state

    override suspend fun getById(id: Long) = state.value.firstOrNull { it.id == id }

    override suspend fun getEnabled() = state.value.filter { it.enabled }

    override suspend fun insert(entity: ReminderEntity): Long {
        val id = nextId++
        state.value = state.value + entity.copy(id = id)
        return id
    }

    override suspend fun update(entity: ReminderEntity) {
        state.value = state.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun setNextTrigger(id: Long, at: Long) {
        state.value = state.value.map { if (it.id == id) it.copy(nextTriggerAt = at) else it }
    }

    override suspend fun deleteById(id: Long) {
        state.value = state.value.filterNot { it.id == id }
    }
}
