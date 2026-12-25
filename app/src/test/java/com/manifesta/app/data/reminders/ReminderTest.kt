package com.manifesta.app.data.reminders

import com.manifesta.app.data.journal.FakeReminderDao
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
import java.time.ZoneOffset
import java.time.ZonedDateTime

private val UTC = ZoneOffset.UTC

private fun at(y: Int, m: Int, d: Int, h: Int, min: Int, sec: Int = 0): ZonedDateTime =
    ZonedDateTime.of(y, m, d, h, min, sec, 0, UTC)

private fun millis(z: ZonedDateTime) = z.toInstant().toEpochMilli()

class ReminderRulesTest {
    // 12 Januari 2026 adalah hari Senin.
    private val mondayTen = at(2026, 1, 12, 10, 0)

    @Test
    fun dailyBeforeNowGoesToTomorrowAndAfterNowStaysToday() {
        assertEquals(at(2026, 1, 13, 7, 0), ReminderRules.nextTrigger(7, 0, ReminderRules.ALL_DAYS, mondayTen))
        assertEquals(at(2026, 1, 12, 11, 0), ReminderRules.nextTrigger(11, 0, ReminderRules.ALL_DAYS, mondayTen))
    }

    @Test
    fun triggerIsStrictlyAfterNow() {
        val exactly = at(2026, 1, 12, 7, 0)
        assertEquals(at(2026, 1, 13, 7, 0), ReminderRules.nextTrigger(7, 0, ReminderRules.ALL_DAYS, exactly))
        assertEquals(exactly.plusSeconds(60), ReminderRules.nextTrigger(7, 1, ReminderRules.ALL_DAYS, exactly))
    }

    @Test
    fun oneTimeUsesTodayOrTomorrow() {
        assertEquals(at(2026, 1, 12, 23, 0), ReminderRules.nextTrigger(23, 0, 0, mondayTen))
        assertEquals(at(2026, 1, 13, 9, 0), ReminderRules.nextTrigger(9, 0, 0, mondayTen))
    }

    @Test
    fun specificWeekdaysAreRespected() {
        val wednesday = ReminderRules.maskOf(setOf(DayOfWeek.WEDNESDAY))
        assertEquals(at(2026, 1, 14, 7, 0), ReminderRules.nextTrigger(7, 0, wednesday, mondayTen))
        val monday = ReminderRules.maskOf(setOf(DayOfWeek.MONDAY))
        assertEquals(at(2026, 1, 19, 7, 0), ReminderRules.nextTrigger(7, 0, monday, mondayTen))
        assertEquals(at(2026, 1, 12, 18, 0), ReminderRules.nextTrigger(18, 0, monday, mondayTen))
    }

    @Test
    fun maskConversionsRoundTrip() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY, DayOfWeek.SUNDAY)
        val mask = ReminderRules.maskOf(days)
        assertEquals(days, ReminderRules.daysOf(mask))
        assertEquals(127, ReminderRules.maskOf(DayOfWeek.entries.toSet()))
        assertEquals(0, ReminderRules.maskOf(emptySet()))
        assertEquals(mask xor 1, ReminderRules.toggleDay(mask, DayOfWeek.MONDAY))
    }
}

internal class FakeScheduler : ReminderScheduler {
    val scheduled = mutableMapOf<Long, Long>()
    val snoozed = mutableMapOf<Long, Long>()
    val cancelled = mutableListOf<Long>()

    override fun schedule(reminder: Reminder, triggerAtMillis: Long) {
        scheduled[reminder.id] = triggerAtMillis
    }

    override fun snooze(reminder: Reminder, triggerAtMillis: Long) {
        snoozed[reminder.id] = triggerAtMillis
    }

    override fun cancel(reminderId: Long) {
        scheduled.remove(reminderId)
        snoozed.remove(reminderId)
        cancelled.add(reminderId)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderRepositoryTest {
    private val dao = FakeReminderDao()
    private val scheduler = FakeScheduler()
    private var now = millis(at(2026, 1, 12, 10, 0))
    private val repo = ReminderRepository(dao, scheduler, { now }, UTC, UnconfinedTestDispatcher())

    private fun reminder(
        hour: Int = 7,
        minute: Int = 0,
        mask: Int = ReminderRules.ALL_DAYS,
        enabled: Boolean = true,
        kind: ReminderKind = ReminderKind.REMINDER,
        label: String = "  Meditate "
    ) = Reminder(0, label, kind, hour, minute, mask, enabled, true, null, 1L)

    @Test
    fun savingEnabledSchedulesTheNextTriggerAndTrimsLabel() = runTest {
        val id = repo.save(reminder())
        assertEquals(millis(at(2026, 1, 13, 7, 0)), scheduler.scheduled[id])
        assertEquals("Meditate", repo.get(id)!!.label)
    }

    @Test
    fun savingDisabledCancelsInsteadOfScheduling() = runTest {
        val id = repo.save(reminder(enabled = false))
        assertTrue(scheduler.scheduled.isEmpty())
        assertTrue(id in scheduler.cancelled)
    }

    @Test
    fun setEnabledSchedulesAndCancels() = runTest {
        val id = repo.save(reminder(enabled = false))
        repo.setEnabled(id, true)
        assertTrue(id in scheduler.scheduled)
        repo.setEnabled(id, false)
        assertFalse(id in scheduler.scheduled)
    }

    @Test
    fun updatingTheTimeReschedules() = runTest {
        val id = repo.save(reminder(hour = 7))
        repo.save(repo.get(id)!!.copy(hour = 12))
        assertEquals(millis(at(2026, 1, 12, 12, 0)), scheduler.scheduled[id])
    }

    @Test
    fun deleteCancelsAndRemoves() = runTest {
        val id = repo.save(reminder())
        repo.delete(id)
        assertNull(repo.get(id))
        assertFalse(id in scheduler.scheduled)
    }

    @Test
    fun oneTimeReminderDisablesItselfAfterFiring() = runTest {
        val id = repo.save(reminder(hour = 11, mask = 0))
        val firedAt = millis(at(2026, 1, 12, 11, 0))
        now = firedAt + 500
        repo.onFired(id, firedAt)
        assertFalse(repo.get(id)!!.enabled)
        assertFalse(id in scheduler.scheduled)
    }

    @Test
    fun repeatingReminderIsRescheduledAfterTheFiredTime() = runTest {
        val id = repo.save(reminder(hour = 11))
        val firedAt = millis(at(2026, 1, 12, 11, 0))
        now = firedAt - 200 // alarm berbunyi sedikit lebih awal dari jam
        repo.onFired(id, firedAt)
        assertEquals(millis(at(2026, 1, 13, 11, 0)), scheduler.scheduled[id])
        assertTrue(repo.get(id)!!.enabled)
    }

    @Test
    fun firedForDeletedReminderJustCancels() = runTest {
        repo.onFired(99L, 0L)
        assertTrue(99L in scheduler.cancelled)
    }

    @Test
    fun rescheduleAllOnlySchedulesEnabledOnes() = runTest {
        val on = repo.save(reminder(hour = 8))
        val off = repo.save(reminder(hour = 9, enabled = false))
        scheduler.scheduled.clear()
        repo.rescheduleAll()
        assertTrue(on in scheduler.scheduled)
        assertFalse(off in scheduler.scheduled)
    }

    @Test
    fun remindersAreSortedByTimeOfDay() = runTest {
        repo.save(reminder(hour = 21, minute = 30, label = "c"))
        repo.save(reminder(hour = 6, minute = 15, label = "a"))
        repo.save(reminder(hour = 6, minute = 45, label = "b"))
        assertEquals(listOf("a", "b", "c"), repo.observeAll().first().map { it.label })
    }
}
