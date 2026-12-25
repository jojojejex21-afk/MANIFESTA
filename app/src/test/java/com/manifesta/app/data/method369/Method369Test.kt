package com.manifesta.app.data.method369

import com.manifesta.app.data.journal.FakeCipher
import com.manifesta.app.data.journal.FakeMethod369Dao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

private fun log(day: Long, m: Int = 0, a: Int = 0, e: Int = 0, text: String = "") =
    Method369Log(day, text, m, a, e)

private fun full(day: Long) = log(day, 3, 6, 9)

class Method369RulesTest {
    @Test
    fun streakCountsConsecutiveCompleteDaysEndingToday() {
        val logs = listOf(full(10), full(9), full(8))
        assertEquals(3, Method369Rules.currentStreak(logs, today = 10))
    }

    @Test
    fun streakSurvivesWhenTodayIsNotCompleteYet() {
        val logs = listOf(log(10, m = 2), full(9), full(8))
        assertEquals(2, Method369Rules.currentStreak(logs, today = 10))
    }

    @Test
    fun streakBreaksOnMissedDay() {
        val logs = listOf(full(10), full(8))
        assertEquals(1, Method369Rules.currentStreak(logs, today = 10))
        assertEquals(0, Method369Rules.currentStreak(emptyList(), today = 10))
    }

    @Test
    fun lastSevenDaysShowsStatusOldestFirst() {
        val week = Method369Rules.lastSevenDays(listOf(full(10), log(8, m = 1)), today = 10)
        assertEquals(7, week.size)
        assertEquals(4L, week.first().dayEpoch)
        assertEquals(DayStatus.COMPLETE, week.last().status)
        assertEquals(DayStatus.PARTIAL, week[4].status)
        assertEquals(DayStatus.NONE, week[0].status)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class Method369RepositoryTest {
    private val dao = FakeMethod369Dao()
    private val repo = Method369Repository(dao, FakeCipher(), UnconfinedTestDispatcher())

    @Test
    fun countsAreClampedBetweenZeroAndTarget() = runTest {
        repeat(5) { repo.adjust(1, Method369Slot.MORNING, +1) }
        assertEquals(3, repo.observeLogs().first().single().morning)
        repeat(5) { repo.adjust(1, Method369Slot.MORNING, -1) }
        assertEquals(0, repo.observeLogs().first().single().morning)
    }

    @Test
    fun newDayInheritsLatestIntention() = runTest {
        repo.setIntention(1, "I am free")
        repo.adjust(2, Method369Slot.EVENING, +1)
        val day2 = repo.observeLogs().first().first { it.dayEpoch == 2L }
        assertEquals("I am free", day2.intention)
        assertEquals(1, day2.evening)
    }

    @Test
    fun intentionIsStoredEncrypted() = runTest {
        repo.setIntention(1, "Secret wish")
        assertNotEquals("Secret wish", dao.raw.single().intentionCipher)
        assertEquals("Secret wish", repo.observeLogs().first().single().intention)
    }
}
