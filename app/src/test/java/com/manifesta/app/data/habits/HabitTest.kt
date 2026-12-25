package com.manifesta.app.data.habits

import com.manifesta.app.data.journal.FakeCipher
import com.manifesta.app.data.journal.FakeHabitDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitRulesTest {
    @Test
    fun currentStreakCountsBackFromTodayOrYesterday() {
        assertEquals(3, HabitRules.currentStreak(setOf(8L, 9L, 10L), today = 10))
        assertEquals(2, HabitRules.currentStreak(setOf(8L, 9L), today = 10))
        assertEquals(0, HabitRules.currentStreak(setOf(7L, 8L), today = 10))
        assertEquals(0, HabitRules.currentStreak(emptySet(), today = 10))
    }

    @Test
    fun longestStreakFindsTheBestRun() {
        assertEquals(0, HabitRules.longestStreak(emptySet()))
        assertEquals(1, HabitRules.longestStreak(setOf(5L)))
        assertEquals(4, HabitRules.longestStreak(setOf(1L, 2L, 3L, 4L, 10L, 11L)))
        assertEquals(3, HabitRules.longestStreak(setOf(20L, 18L, 19L, 1L)))
    }

    @Test
    fun lastSevenDaysIsOldestFirstAndMarksDone() {
        val week = HabitRules.lastSevenDays(setOf(10L, 8L), today = 10)
        assertEquals(7, week.size)
        assertEquals(4L, week.first().day)
        assertTrue(week.last().done)
        assertTrue(week[4].done)
        assertFalse(week[5].done)
    }

    @Test
    fun doneTodayChecksMembership() {
        assertTrue(HabitRules.isDoneToday(setOf(10L), 10))
        assertFalse(HabitRules.isDoneToday(setOf(9L), 10))
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HabitRepositoryTest {
    private val dao = FakeHabitDao()
    private val repo = HabitRepository(dao, FakeCipher(), UnconfinedTestDispatcher())

    @Test
    fun nameIsTrimmedEncryptedAndBlankIsIgnored() = runTest {
        assertNull(repo.add("   "))
        repo.add("  Meditate ", now = 1L)
        assertNotEquals("Meditate", dao.rawHabits.single().nameCipher)
        assertEquals("Meditate", repo.observeHabits().first().single().name)
    }

    @Test
    fun habitsKeepCreationOrderAndLogsAttachToTheRightHabit() = runTest {
        val a = repo.add("A", now = 1L)!!
        val b = repo.add("B", now = 2L)!!
        repo.setDone(a, 10, true)
        repo.setDone(a, 11, true)
        repo.setDone(b, 10, true)
        val list = repo.observeHabits().first()
        assertEquals(listOf("A", "B"), list.map { it.name })
        assertEquals(setOf(10L, 11L), list[0].doneDays)
        assertEquals(setOf(10L), list[1].doneDays)
    }

    @Test
    fun togglingOffRemovesTheDay() = runTest {
        val id = repo.add("A", now = 1L)!!
        repo.setDone(id, 10, true)
        repo.setDone(id, 10, false)
        assertTrue(repo.observeHabits().first().single().doneDays.isEmpty())
    }

    @Test
    fun renameChangesNameButBlankIsIgnored() = runTest {
        val id = repo.add("Old", now = 1L)!!
        repo.rename(id, "New")
        repo.rename(id, "  ")
        assertEquals("New", repo.observeHabits().first().single().name)
    }

    @Test
    fun deleteRemovesHabitAndItsLogs() = runTest {
        val id = repo.add("A", now = 1L)!!
        repo.setDone(id, 10, true)
        repo.delete(id)
        assertTrue(repo.observeHabits().first().isEmpty())
        assertTrue(dao.rawLogs.isEmpty())
    }
}
