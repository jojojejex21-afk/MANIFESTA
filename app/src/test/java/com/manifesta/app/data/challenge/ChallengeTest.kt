package com.manifesta.app.data.challenge

import com.manifesta.app.data.journal.FakeChallengeDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeRulesTest {
    @Test
    fun currentDayStartsAtOneAndStopsAtLength() {
        assertEquals(1, ChallengeRules.currentDay(startDay = 10, today = 10, length = 7))
        assertEquals(3, ChallengeRules.currentDay(startDay = 10, today = 12, length = 7))
        assertEquals(7, ChallengeRules.currentDay(startDay = 10, today = 99, length = 7))
        assertEquals(1, ChallengeRules.currentDay(startDay = 10, today = 5, length = 7))
    }

    @Test
    fun onlyArrivedDaysCanBeCompleted() {
        assertTrue(ChallengeRules.canComplete(day = 2, currentDay = 3))
        assertTrue(ChallengeRules.canComplete(day = 3, currentDay = 3))
        assertFalse(ChallengeRules.canComplete(day = 4, currentDay = 3))
        assertFalse(ChallengeRules.canComplete(day = 0, currentDay = 3))
    }

    @Test
    fun finishedOnlyWhenEveryDayIsDone() {
        assertTrue(ChallengeRules.isFinished((1..7).toSet(), 7))
        assertFalse(ChallengeRules.isFinished((1..6).toSet(), 7))
        assertFalse(ChallengeRules.isFinished(emptySet(), 7))
    }

    @Test
    fun typesHaveExpectedLengthsAndIds() {
        assertEquals(7, ChallengeType.SEVEN.length)
        assertEquals(30, ChallengeType.THIRTY.length)
        assertEquals("c7", ChallengeType.SEVEN.id)
        assertEquals("c30", ChallengeType.THIRTY.id)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ChallengeRepositoryTest {
    private val dao = FakeChallengeDao()
    private val repo = ChallengeRepository(dao, UnconfinedTestDispatcher())

    @Test
    fun notStartedByDefault() = runTest {
        val progress = repo.observeProgress(ChallengeType.SEVEN).first()
        assertNull(progress.startDay)
        assertTrue(progress.doneDays.isEmpty())
    }

    @Test
    fun startSetsStartDayAndMarkingDaysWorks() = runTest {
        repo.start(ChallengeType.SEVEN, today = 100)
        repo.setDayDone(ChallengeType.SEVEN, day = 1, done = true, today = 100)
        val progress = repo.observeProgress(ChallengeType.SEVEN).first()
        assertEquals(100L, progress.startDay)
        assertEquals(setOf(1), progress.doneDays)
        repo.setDayDone(ChallengeType.SEVEN, day = 1, done = false, today = 100)
        assertTrue(repo.observeProgress(ChallengeType.SEVEN).first().doneDays.isEmpty())
    }

    @Test
    fun futureDaysAreIgnoredButMissedDaysCanBeCaughtUp() = runTest {
        repo.start(ChallengeType.SEVEN, today = 100)
        repo.setDayDone(ChallengeType.SEVEN, day = 3, done = true, today = 100)
        assertTrue(dao.rawDays.isEmpty())
        repo.setDayDone(ChallengeType.SEVEN, day = 1, done = true, today = 102)
        assertEquals(setOf(1), repo.observeProgress(ChallengeType.SEVEN).first().doneDays)
    }

    @Test
    fun challengesAreIndependentAndResetClearsOne() = runTest {
        repo.start(ChallengeType.SEVEN, today = 1)
        repo.start(ChallengeType.THIRTY, today = 1)
        repo.setDayDone(ChallengeType.SEVEN, 1, true, today = 1)
        repo.setDayDone(ChallengeType.THIRTY, 1, true, today = 1)
        repo.reset(ChallengeType.SEVEN)
        assertNull(repo.observeProgress(ChallengeType.SEVEN).first().startDay)
        assertEquals(setOf(1), repo.observeProgress(ChallengeType.THIRTY).first().doneDays)
    }

    @Test
    fun restartingClearsOldProgress() = runTest {
        repo.start(ChallengeType.SEVEN, today = 1)
        repo.setDayDone(ChallengeType.SEVEN, 1, true, today = 1)
        repo.start(ChallengeType.SEVEN, today = 50)
        val progress = repo.observeProgress(ChallengeType.SEVEN).first()
        assertEquals(50L, progress.startDay)
        assertTrue(progress.doneDays.isEmpty())
    }
}
