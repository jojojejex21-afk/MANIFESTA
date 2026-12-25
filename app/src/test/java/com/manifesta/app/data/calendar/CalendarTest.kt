package com.manifesta.app.data.calendar

import com.manifesta.app.data.habits.HabitRepository
import com.manifesta.app.data.journal.FakeCipher
import com.manifesta.app.data.journal.FakeHabitDao
import com.manifesta.app.data.journal.FakeJournalDao
import com.manifesta.app.data.journal.FakeMethod369Dao
import com.manifesta.app.data.journal.FakeMoodDao
import com.manifesta.app.data.journal.FakeRitualDao
import com.manifesta.app.data.journal.JournalRepository
import com.manifesta.app.data.journal.JournalType
import com.manifesta.app.data.method369.Method369Repository
import com.manifesta.app.data.method369.Method369Slot
import com.manifesta.app.data.mood.MoodRepository
import com.manifesta.app.data.ritual.RitualPeriod
import com.manifesta.app.data.ritual.RitualRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.YearMonth
import java.time.ZoneOffset

private const val DAY_MS = 86_400_000L

class ActivityRulesTest {
    private val utc = ZoneOffset.UTC

    @Test
    fun mergeCountsEachSourceOnItsOwnDay() {
        val result = ActivityRules.merge(
            habitDays = listOf(10L, 10L, 11L),
            ritualDays = listOf(10L),
            method369 = mapOf(10L to 5, 12L to 0),
            moodTimes = listOf(11 * DAY_MS + 5),
            journalTimes = listOf(10 * DAY_MS + 1, 10 * DAY_MS + 2),
            zone = utc
        )
        val day10 = result.getValue(10L)
        assertEquals(2, day10.habits)
        assertEquals(1, day10.ritual)
        assertEquals(5, day10.method369)
        assertEquals(2, day10.journal)
        assertEquals(4, day10.kinds)
        assertEquals(1, result.getValue(11L).mood)
        assertEquals(2, result.getValue(11L).kinds)
        assertNull(result[12L])
    }

    @Test
    fun emptyActivityHasNoKinds() {
        assertTrue(DayActivity().isEmpty)
        assertFalse(DayActivity(mood = 1).isEmpty)
    }

    @Test
    fun dayOfRespectsTheTimeZone() {
        val almostMidnightUtc = DAY_MS - 1
        assertEquals(0L, ActivityRules.dayOf(almostMidnightUtc, ZoneOffset.UTC))
        assertEquals(1L, ActivityRules.dayOf(almostMidnightUtc, ZoneOffset.ofHours(2)))
    }
}

class CalendarRulesTest {
    @Test
    fun january2026StartsOnThursday() {
        val month = YearMonth.of(2026, 1)
        val monday = CalendarRules.monthGrid(month, DayOfWeek.MONDAY)
        assertEquals(3, monday.takeWhile { it == null }.size)
        assertEquals(35, monday.size)
        val sunday = CalendarRules.monthGrid(month, DayOfWeek.SUNDAY)
        assertEquals(4, sunday.takeWhile { it == null }.size)
        assertEquals(35, sunday.size)
        assertEquals(31, monday.filterNotNull().size)
        assertEquals(month.atDay(1).toEpochDay(), monday.filterNotNull().first())
    }

    @Test
    fun gridLengthIsAlwaysAMultipleOfSeven() {
        for (m in 1..12) {
            for (first in DayOfWeek.entries) {
                assertEquals(0, CalendarRules.monthGrid(YearMonth.of(2026, m), first).size % 7)
            }
        }
    }

    @Test
    fun february2026FitsExactlyWhenWeekStartsOnSunday() {
        val grid = CalendarRules.monthGrid(YearMonth.of(2026, 2), DayOfWeek.SUNDAY)
        assertEquals(28, grid.size)
        assertTrue(grid.none { it == null })
    }

    @Test
    fun intensityGrowsWithKindsAndCapsAtThree() {
        assertEquals(0, CalendarRules.intensity(0))
        assertEquals(1, CalendarRules.intensity(1))
        assertEquals(2, CalendarRules.intensity(2))
        assertEquals(3, CalendarRules.intensity(3))
        assertEquals(3, CalendarRules.intensity(5))
    }

    @Test
    fun activeDaysCountsOnlyDaysInThatMonth() {
        val month = YearMonth.of(2026, 1)
        val d1 = month.atDay(1).toEpochDay()
        val activity = mapOf(
            d1 to DayActivity(habits = 1),
            d1 + 1 to DayActivity(),
            month.atDay(1).minusDays(1).toEpochDay() to DayActivity(mood = 1)
        )
        assertEquals(1, CalendarRules.activeDays(month, activity))
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressCalendarRepositoryTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val cipher = FakeCipher()
    private val habitDao = FakeHabitDao()
    private val ritualDao = FakeRitualDao()
    private val method369Dao = FakeMethod369Dao()
    private val moodDao = FakeMoodDao()
    private val journalDao = FakeJournalDao()

    private val calendar = ProgressCalendarRepository(
        habitDao, ritualDao, method369Dao, moodDao, journalDao, ZoneOffset.UTC, dispatcher
    )

    @Test
    fun combinesAllSourcesIntoOneDay() = runTest {
        val day = 20L
        val habits = HabitRepository(habitDao, cipher, dispatcher)
        val habitId = habits.add("Read", now = 1L)!!
        habits.setDone(habitId, day, true)

        val ritual = RitualRepository(ritualDao, cipher, dispatcher)
        ritual.addStep(RitualPeriod.MORNING, "Stretch")
        val stepId = ritual.observeDay(day).first().single().id
        ritual.setDone(stepId, day, true)

        Method369Repository(method369Dao, cipher, dispatcher)
            .adjust(day, Method369Slot.MORNING, +2)
        MoodRepository(moodDao, cipher, dispatcher).add(4, "ok", now = day * DAY_MS + 100)
        JournalRepository(journalDao, cipher, dispatcher)
            .add(JournalType.GRATITUDE, "t", "b", now = day * DAY_MS + 200)

        val activity = calendar.observeActivity().first().getValue(day)
        assertEquals(1, activity.habits)
        assertEquals(1, activity.ritual)
        assertEquals(2, activity.method369)
        assertEquals(1, activity.mood)
        assertEquals(1, activity.journal)
        assertEquals(5, activity.kinds)
    }

    @Test
    fun emptyDatabasesGiveEmptyCalendar() = runTest {
        assertTrue(calendar.observeActivity().first().isEmpty())
    }
}
