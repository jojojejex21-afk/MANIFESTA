package com.manifesta.app.data.reminders

import com.manifesta.app.data.journal.FakeReminderDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class ReminderSoundTest {
    private val default = "content://settings/system/alarm_alert"

    @Test
    fun pickerResultMapsToStoredValue() {
        assertEquals(ReminderSound.SILENT, ReminderSound.fromPicked(null, default))
        assertNull(ReminderSound.fromPicked(default, default))
        assertEquals("content://media/internal/audio/media/42", ReminderSound.fromPicked("content://media/internal/audio/media/42", default))
    }

    @Test
    fun existingSelectionForPicker() {
        assertEquals(default, ReminderSound.existingForPicker(null, default))
        assertNull(ReminderSound.existingForPicker(ReminderSound.SILENT, default))
        assertEquals("x", ReminderSound.existingForPicker("x", default))
    }
}

class ReminderChannelsTest {
    @Test
    fun idIsStableForTheSameSettings() {
        assertEquals(
            ReminderChannels.id(ReminderKind.ALARM, true, "content://a"),
            ReminderChannels.id(ReminderKind.ALARM, true, "content://a")
        )
    }

    @Test
    fun differentKindVibrationOrSoundGiveDifferentChannels() {
        val base = ReminderChannels.id(ReminderKind.ALARM, true, null)
        assertNotEquals(base, ReminderChannels.id(ReminderKind.REMINDER, true, null))
        assertNotEquals(base, ReminderChannels.id(ReminderKind.ALARM, false, null))
        assertNotEquals(base, ReminderChannels.id(ReminderKind.ALARM, true, ReminderSound.SILENT))
        assertNotEquals(base, ReminderChannels.id(ReminderKind.ALARM, true, "content://a"))
        assertNotEquals(
            ReminderChannels.id(ReminderKind.ALARM, true, "content://a"),
            ReminderChannels.id(ReminderKind.ALARM, true, "content://b")
        )
    }

    @Test
    fun idsUseOnlySafeCharacters() {
        val id = ReminderChannels.id(ReminderKind.REMINDER, false, "content://weird uri/with spaces?x=1")
        assertTrue(id.all { it.isLetterOrDigit() || it == '_' })
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderSnoozeTest {
    private val dao = FakeReminderDao()
    private val scheduler = FakeScheduler()
    private val now = 1_000_000L
    private val repo = ReminderRepository(dao, scheduler, { now }, ZoneOffset.UTC, UnconfinedTestDispatcher())

    private fun reminder() = Reminder(0, "A", ReminderKind.ALARM, 7, 0, ReminderRules.ALL_DAYS, true, true, null, 1L)

    @Test
    fun snoozeSchedulesASeparateOneShotAndKeepsTheRegularSchedule() = runTest {
        val id = repo.save(reminder())
        val regular = scheduler.scheduled.getValue(id)
        repo.snooze(id, minutes = 10)
        assertEquals(now + 10 * 60_000L, scheduler.snoozed[id])
        assertEquals(regular, scheduler.scheduled[id])
    }

    @Test
    fun snoozeOfUnknownReminderDoesNothing() = runTest {
        repo.snooze(404L)
        assertTrue(scheduler.snoozed.isEmpty())
    }

    @Test
    fun cancelAndDeleteAlsoClearTheSnooze() = runTest {
        val id = repo.save(reminder())
        repo.snooze(id)
        repo.delete(id)
        assertFalse(id in scheduler.snoozed)
    }

    @Test
    fun defaultSnoozeIsTenMinutes() = runTest {
        val id = repo.save(reminder())
        repo.snooze(id)
        assertEquals(now + ReminderRepository.SNOOZE_MINUTES * 60_000L, scheduler.snoozed[id])
        assertEquals(10, ReminderRepository.SNOOZE_MINUTES)
    }
}
