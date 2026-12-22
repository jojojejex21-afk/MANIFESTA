package com.manifesta.app.data.goals

import com.manifesta.app.data.journal.FakeCipher
import com.manifesta.app.data.journal.FakeGoalDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun goal(
    id: Long,
    steps: List<Boolean> = emptyList(),
    target: Long? = null,
    achieved: Boolean = false
) = Goal(
    id = id,
    title = "G$id",
    note = "",
    targetDay = target,
    createdAt = id,
    completedAt = if (achieved) 1L else null,
    milestones = steps.mapIndexed { i, done -> Milestone(i.toLong(), "s$i", done) }
)

class GoalRulesTest {
    @Test
    fun progressIsRatioOfDoneSteps() {
        assertEquals(0f, goal(1).progress, 0f)
        assertEquals(0.5f, goal(1, listOf(true, false)).progress, 0.001f)
        assertEquals(1f, goal(1, listOf(false), achieved = true).progress, 0f)
    }

    @Test
    fun daysLeftIsNegativeWhenOverdueAndNullWhenAchievedOrNoTarget() {
        assertEquals(5L, GoalRules.daysLeft(goal(1, target = 15), today = 10))
        assertEquals(-2L, GoalRules.daysLeft(goal(1, target = 8), today = 10))
        assertNull(GoalRules.daysLeft(goal(1), today = 10))
        assertNull(GoalRules.daysLeft(goal(1, target = 8, achieved = true), today = 10))
    }

    @Test
    fun statsCountsAverageAndUpcomingDeadlines() {
        val goals = listOf(
            goal(1, listOf(true, true), target = 30),
            goal(2, listOf(false, false), target = 20),
            goal(3, achieved = true, target = 5),
            goal(4)
        )
        val stats = GoalRules.stats(goals, today = 10)
        assertEquals(3, stats.active)
        assertEquals(1, stats.achieved)
        assertEquals(1f / 3f, stats.averageProgress, 0.001f)
        assertEquals(listOf(2L, 1L), stats.upcoming.map { it.id })
    }

    @Test
    fun emptyStatsAreZero() {
        val stats = GoalRules.stats(emptyList(), today = 1)
        assertEquals(0, stats.active)
        assertEquals(0f, stats.averageProgress, 0f)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GoalRepositoryTest {
    private val dao = FakeGoalDao()
    private val repo = GoalRepository(dao, FakeCipher(), UnconfinedTestDispatcher())

    @Test
    fun addStoresEncryptedGoalWithOrderedSteps() = runTest {
        val id = repo.add("Run a marathon", "For health", 100L, listOf("Buy shoes", "Train"), now = 1L)
        assertNotEquals("Run a marathon", dao.rawGoals.single().titleCipher)
        val goal = repo.get(id)!!
        assertEquals("Run a marathon", goal.title)
        assertEquals(listOf("Buy shoes", "Train"), goal.milestones.map { it.text })
        assertEquals(100L, goal.targetDay)
    }

    @Test
    fun togglingStepsChangesProgress() = runTest {
        val id = repo.add("G", "", null, listOf("a", "b"), now = 1L)
        val first = repo.get(id)!!.milestones.first()
        repo.setMilestoneDone(first.id, true)
        assertEquals(0.5f, repo.observeGoal(id).first()!!.progress, 0.001f)
    }

    @Test
    fun addedMilestoneGoesToTheEnd() = runTest {
        val id = repo.add("G", "", null, listOf("a"), now = 1L)
        repo.addMilestone(id, "b")
        assertEquals(listOf("a", "b"), repo.get(id)!!.milestones.map { it.text })
    }

    @Test
    fun achievedGoalsSortAfterActiveOnes() = runTest {
        val first = repo.add("First", "", null, emptyList(), now = 1L)
        repo.add("Second", "", null, emptyList(), now = 2L)
        repo.setAchieved(first, true, now = 3L)
        val list = repo.observeGoals().first()
        assertEquals(listOf("Second", "First"), list.map { it.title })
        assertTrue(list.last().isAchieved)
        repo.setAchieved(first, false)
        assertEquals(listOf("Second", "First"), repo.observeGoals().first().map { it.title })
    }

    @Test
    fun updateChangesFieldsAndDeleteCascadesToSteps() = runTest {
        val id = repo.add("Old", "n", null, listOf("a"), now = 1L)
        repo.update(id, "New", "m", 50L)
        assertEquals("New", repo.get(id)!!.title)
        repo.delete(id)
        assertNull(repo.get(id))
        assertTrue(dao.rawMilestones.isEmpty())
    }
}
