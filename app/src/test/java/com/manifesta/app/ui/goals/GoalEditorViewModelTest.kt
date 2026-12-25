package com.manifesta.app.ui.goals

import com.manifesta.app.data.goals.GoalRepository
import com.manifesta.app.data.journal.FakeCipher
import com.manifesta.app.data.journal.FakeGoalDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GoalEditorViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val dao = FakeGoalDao()
    private val repo = GoalRepository(dao, FakeCipher(), dispatcher)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun goalWithoutTitleIsNotSaved() {
        var done = false
        GoalEditorViewModel(repo, null, today = 10).save { done = true }
        assertTrue(done)
        assertTrue(dao.rawGoals.isEmpty())
    }

    @Test
    fun newGoalIsSavedWithDraftStepsAndTarget() = runTest {
        val vm = GoalEditorViewModel(repo, null, today = 10)
        vm.onTitleChange("  Learn guitar ")
        vm.setTarget(30)
        vm.addStep("Buy a guitar")
        vm.addStep("   ")
        vm.save {}
        val goal = repo.observeGoals().first().single()
        assertEquals("Learn guitar", goal.title)
        assertEquals(40L, goal.targetDay)
        assertEquals(listOf("Buy a guitar"), goal.milestones.map { it.text })
    }

    @Test
    fun savingTwiceDoesNotDuplicate() = runTest {
        val vm = GoalEditorViewModel(repo, null, today = 10)
        vm.onTitleChange("Goal")
        vm.save {}
        vm.onTitleChange("Goal 2")
        vm.save {}
        assertEquals(1, dao.rawGoals.size)
    }

    @Test
    fun existingGoalAddsTogglesAndAchieves() = runTest {
        val id = repo.add("Goal", "", null, emptyList(), now = 1L)
        val vm = GoalEditorViewModel(repo, id, today = 10)
        vm.addStep("Step one")
        val step = repo.get(id)!!.milestones.single()
        vm.toggleStep(step)
        assertTrue(repo.get(id)!!.milestones.single().done)
        vm.toggleAchieved()
        assertTrue(repo.get(id)!!.isAchieved)
    }

    @Test
    fun deleteRemovesGoal() = runTest {
        val id = repo.add("Goal", "", null, emptyList(), now = 1L)
        var done = false
        GoalEditorViewModel(repo, id, today = 10).delete { done = true }
        assertTrue(done)
        assertNull(repo.get(id))
    }
}
