package com.manifesta.app.data.ritual

import com.manifesta.app.data.journal.FakeCipher
import com.manifesta.app.data.journal.FakeRitualDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private fun step(id: Long, done: Boolean) =
    RitualStep(id, RitualPeriod.MORNING, "s$id", id.toInt(), done)

class RitualRulesTest {
    @Test
    fun progressAndCompletion() {
        val steps = listOf(step(1, true), step(2, false))
        assertEquals(1, RitualRules.doneCount(steps))
        assertEquals(0.5f, RitualRules.progress(steps), 0.001f)
        assertFalse(RitualRules.isComplete(steps))
        assertTrue(RitualRules.isComplete(listOf(step(1, true), step(2, true))))
    }

    @Test
    fun emptyRitualIsNeverComplete() {
        assertFalse(RitualRules.isComplete(emptyList()))
        assertEquals(0f, RitualRules.progress(emptyList()), 0f)
    }

    @Test
    fun periodFollowsTheHour() {
        assertEquals(RitualPeriod.MORNING, RitualRules.periodForHour(6))
        assertEquals(RitualPeriod.MORNING, RitualRules.periodForHour(14))
        assertEquals(RitualPeriod.EVENING, RitualRules.periodForHour(15))
        assertEquals(RitualPeriod.EVENING, RitualRules.periodForHour(23))
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RitualRepositoryTest {
    private val dao = FakeRitualDao()
    private val repo = RitualRepository(dao, FakeCipher(), UnconfinedTestDispatcher())

    @Test
    fun stepTextIsTrimmedEncryptedAndBlankIgnored() = runTest {
        repo.addStep(RitualPeriod.MORNING, "   ")
        repo.addStep(RitualPeriod.MORNING, " Stretch ")
        assertNotEquals("Stretch", dao.rawSteps.single().textCipher)
        assertEquals("Stretch", repo.observeDay(1).first().single().text)
    }

    @Test
    fun stepsKeepOrderPerPeriodAndPeriodsAreIndependent() = runTest {
        repo.addSteps(RitualPeriod.MORNING, listOf("A", "B", "C"))
        repo.addStep(RitualPeriod.EVENING, "X")
        repo.addStep(RitualPeriod.MORNING, "D")
        val all = repo.observeDay(1).first()
        val morning = all.filter { it.period == RitualPeriod.MORNING }
        assertEquals(listOf("A", "B", "C", "D"), morning.map { it.text })
        assertEquals(listOf(0, 1, 2, 3), morning.map { it.position })
        assertEquals(0, all.first { it.period == RitualPeriod.EVENING }.position)
    }

    @Test
    fun checkmarksAreOnlyForTheObservedDay() = runTest {
        repo.addStep(RitualPeriod.MORNING, "A")
        val id = repo.observeDay(1).first().single().id
        repo.setDone(id, day = 1, done = true)
        assertTrue(repo.observeDay(1).first().single().done)
        assertFalse(repo.observeDay(2).first().single().done)
        repo.setDone(id, day = 1, done = false)
        assertFalse(repo.observeDay(1).first().single().done)
    }

    @Test
    fun deletingAStepRemovesItsLogs() = runTest {
        repo.addStep(RitualPeriod.EVENING, "A")
        val id = repo.observeDay(1).first().single().id
        repo.setDone(id, 1, true)
        repo.deleteStep(id)
        assertTrue(repo.observeDay(1).first().isEmpty())
        assertTrue(dao.rawLogs.isEmpty())
    }
}
