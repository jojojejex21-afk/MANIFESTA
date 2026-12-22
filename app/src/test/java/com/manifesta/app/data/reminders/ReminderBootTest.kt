package com.manifesta.app.data.reminders

import com.manifesta.app.data.journal.FakeReminderDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

private val UTC = ZoneOffset.UTC
private fun ms(y: Int, m: Int, d: Int, h: Int, min: Int) =
    ZonedDateTime.of(y, m, d, h, min, 0, 0, UTC).toInstant().toEpochMilli()

class BootActionsTest {
    @Test
    fun relevantSystemBroadcastsTriggerRescheduling() {
        assertTrue(BootActions.shouldReschedule(BootActions.BOOT_COMPLETED))
        assertTrue(BootActions.shouldReschedule(BootActions.QUICKBOOT_POWERON))
        assertTrue(BootActions.shouldReschedule(BootActions.PACKAGE_REPLACED))
        assertTrue(BootActions.shouldReschedule(BootActions.TIMEZONE_CHANGED))
        assertTrue(BootActions.shouldReschedule(BootActions.TIME_SET))
    }

    @Test
    fun otherOrMissingActionsAreIgnored() {
        assertFalse(BootActions.shouldReschedule("android.intent.action.SCREEN_ON"))
        assertFalse(BootActions.shouldReschedule(null))
    }

    @Test
    fun onlyClockAndZoneChangesForceRecompute() {
        assertTrue(BootActions.needsRecompute(BootActions.TIMEZONE_CHANGED))
        assertTrue(BootActions.needsRecompute(BootActions.TIME_SET))
        assertFalse(BootActions.needsRecompute(BootActions.BOOT_COMPLETED))
        assertFalse(BootActions.needsRecompute(BootActions.PACKAGE_REPLACED))
    }
}

class RescheduleActionTest {
    private val now = 1_000_000_000L
    private fun r(stored: Long, mask: Int = ReminderRules.ALL_DAYS) =
        Reminder(1, "", ReminderKind.ALARM, 7, 0, mask, true, true, null, 0L, stored)

    @Test
    fun futureStoredTriggerIsKept() {
        assertEquals(RescheduleAction.KEEP, ReminderRules.rescheduleAction(r(now + 1), now, false))
    }

    @Test
    fun recentlyMissedFiresSoon() {
        assertEquals(RescheduleAction.FIRE_SOON, ReminderRules.rescheduleAction(r(now - 60_000), now, false))
        assertEquals(
            RescheduleAction.FIRE_SOON,
            ReminderRules.rescheduleAction(r(now - ReminderRules.MISSED_GRACE_MS), now, false)
        )
    }

    @Test
    fun longMissedRepeatingGoesToNextAndOneTimeIsDisabled() {
        val old = now - ReminderRules.MISSED_GRACE_MS - 1
        assertEquals(RescheduleAction.NEXT_REGULAR, ReminderRules.rescheduleAction(r(old), now, false))
        assertEquals(RescheduleAction.DISABLE, ReminderRules.rescheduleAction(r(old, mask = 0), now, false))
    }

    @Test
    fun unscheduledOrRecomputeAlwaysComputesNext() {
        assertEquals(RescheduleAction.NEXT_REGULAR, ReminderRules.rescheduleAction(r(0), now, false))
        assertEquals(RescheduleAction.NEXT_REGULAR, ReminderRules.rescheduleAction(r(now + 1), now, true))
        assertEquals(RescheduleAction.NEXT_REGULAR, ReminderRules.rescheduleAction(r(now - 10, mask = 0), now, true))
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderRebootTest {
    private val dao = FakeReminderDao()
    private val scheduler = FakeScheduler()
    private var now = ms(2026, 1, 12, 10, 0)
    private val repo = ReminderRepository(dao, scheduler, { now }, UTC, UnconfinedTestDispatcher())

    private fun alarm(hour: Int, mask: Int = ReminderRules.ALL_DAYS) =
        Reminder(0, "A", ReminderKind.ALARM, hour, 0, mask, true, true, null, 1L)

    @Test
    fun savingStoresTheNextTriggerTime() = runTest {
        val id = repo.save(alarm(7))
        assertEquals(ms(2026, 1, 13, 7, 0), repo.get(id)!!.nextTriggerAt)
    }

    @Test
    fun disablingClearsTheStoredTrigger() = runTest {
        val id = repo.save(alarm(7))
        repo.setEnabled(id, false)
        assertEquals(0L, repo.get(id)!!.nextTriggerAt)
    }

    @Test
    fun rebootBeforeTheAlarmKeepsTheOriginalTrigger() = runTest {
        val id = repo.save(alarm(7))
        val stored = repo.get(id)!!.nextTriggerAt
        scheduler.scheduled.clear()
        now = ms(2026, 1, 12, 23, 0) // restart malam hari, alarm besok pagi
        repo.rescheduleAll()
        assertEquals(stored, scheduler.scheduled[id])
    }

    @Test
    fun oneTimeAlarmMissedWhilePhoneWasOffFiresSoonIfRecent() = runTest {
        val id = repo.save(alarm(11, mask = 0)) // hari ini 11:00
        scheduler.scheduled.clear()
        now = ms(2026, 1, 12, 11, 5) // HP baru menyala 5 menit setelahnya
        repo.rescheduleAll()
        assertEquals(now + ReminderRules.FIRE_SOON_DELAY_MS, scheduler.scheduled[id])
        assertTrue(repo.get(id)!!.enabled)
    }

    @Test
    fun oneTimeAlarmMissedLongAgoIsDisabledNotMovedToTomorrow() = runTest {
        val id = repo.save(alarm(11, mask = 0))
        scheduler.scheduled.clear()
        now = ms(2026, 1, 12, 15, 0)
        repo.rescheduleAll()
        assertFalse(repo.get(id)!!.enabled)
        assertNull(scheduler.scheduled[id])
        assertTrue(id in scheduler.cancelled)
    }

    @Test
    fun repeatingAlarmMissedLongAgoJumpsToTheNextOccurrence() = runTest {
        val id = repo.save(alarm(11)) // 11:00 hari ini
        scheduler.scheduled.clear()
        now = ms(2026, 1, 12, 15, 0)
        repo.rescheduleAll()
        assertEquals(ms(2026, 1, 13, 11, 0), scheduler.scheduled[id])
        assertEquals(ms(2026, 1, 13, 11, 0), repo.get(id)!!.nextTriggerAt)
        assertTrue(repo.get(id)!!.enabled)
    }

    @Test
    fun recomputeIgnoresTheStoredTrigger() = runTest {
        val id = repo.save(alarm(7))
        scheduler.scheduled.clear()
        now = ms(2026, 1, 12, 5, 0) // jam berubah mundur: sekarang jam 05:00
        repo.rescheduleAll(recompute = true)
        assertEquals(ms(2026, 1, 12, 7, 0), scheduler.scheduled[id])
    }

    @Test
    fun firingAdvancesTheStoredTrigger() = runTest {
        val id = repo.save(alarm(11))
        val firedAt = ms(2026, 1, 12, 11, 0)
        now = firedAt + 300
        repo.onFired(id, firedAt)
        assertEquals(ms(2026, 1, 13, 11, 0), repo.get(id)!!.nextTriggerAt)
    }

    @Test
    fun disabledRemindersAreNotRescheduledAfterBoot() = runTest {
        val id = repo.save(alarm(7))
        repo.setEnabled(id, false)
        scheduler.scheduled.clear()
        repo.rescheduleAll()
        assertTrue(scheduler.scheduled.isEmpty())
    }
}
