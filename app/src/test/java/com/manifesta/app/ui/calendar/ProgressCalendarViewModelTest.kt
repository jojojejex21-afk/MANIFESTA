package com.manifesta.app.ui.calendar

import com.manifesta.app.data.calendar.ProgressCalendarRepository
import com.manifesta.app.data.journal.FakeHabitDao
import com.manifesta.app.data.journal.FakeJournalDao
import com.manifesta.app.data.journal.FakeMethod369Dao
import com.manifesta.app.data.journal.FakeMoodDao
import com.manifesta.app.data.journal.FakeRitualDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressCalendarViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val today = LocalDate.of(2026, 1, 15).toEpochDay()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun newViewModel() = ProgressCalendarViewModel(
        ProgressCalendarRepository(
            FakeHabitDao(), FakeRitualDao(), FakeMethod369Dao(), FakeMoodDao(), FakeJournalDao(),
            ZoneOffset.UTC, dispatcher
        ),
        today
    )

    @Test
    fun startsOnCurrentMonthWithTodaySelectedAndCannotGoForward() {
        val vm = newViewModel()
        assertEquals(YearMonth.of(2026, 1), vm.month)
        assertEquals(today, vm.selectedDay)
        assertFalse(vm.canGoNext)
        vm.nextMonth()
        assertEquals(YearMonth.of(2026, 1), vm.month)
    }

    @Test
    fun previousThenNextReturnsAndGoToTodayResets() {
        val vm = newViewModel()
        vm.previousMonth()
        vm.previousMonth()
        assertEquals(YearMonth.of(2025, 11), vm.month)
        assertTrue(vm.canGoNext)
        vm.nextMonth()
        assertEquals(YearMonth.of(2025, 12), vm.month)
        vm.selectDay(today - 5)
        vm.goToToday()
        assertEquals(YearMonth.of(2026, 1), vm.month)
        assertEquals(today, vm.selectedDay)
    }
}
