package com.manifesta.app.ui.reminders

import com.manifesta.app.data.journal.FakeReminderDao
import com.manifesta.app.data.reminders.FakeScheduler
import com.manifesta.app.data.reminders.Reminder
import com.manifesta.app.data.reminders.ReminderKind
import com.manifesta.app.data.reminders.ReminderRepository
import com.manifesta.app.data.reminders.ReminderRules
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
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderEditorViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val scheduler = FakeScheduler()
    private val repo = ReminderRepository(
        FakeReminderDao(), scheduler, { 0L }, ZoneOffset.UTC, dispatcher
    )

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun newReminderDefaultsToNextHourEveryDay() {
        val vm = ReminderEditorViewModel(repo, null, now = LocalTime.of(9, 30))
        assertEquals(10, vm.hour)
        assertEquals(0, vm.minute)
        assertEquals(ReminderRules.ALL_DAYS, vm.daysMask)
        assertEquals(ReminderKind.REMINDER, vm.kind)
    }

    @Test
    fun defaultHourWrapsAfterMidnight() {
        assertEquals(0, ReminderEditorViewModel(repo, null, now = LocalTime.of(23, 10)).hour)
    }

    @Test
    fun saveCreatesAnEnabledScheduledReminder() = runTest {
        val vm = ReminderEditorViewModel(repo, null, now = LocalTime.of(9, 0), clock = { 5L })
        vm.setKind(ReminderKind.ALARM)
        vm.setTime(6, 45)
        vm.onLabelChange(" Wake up ")
        vm.toggleDay(DayOfWeek.SUNDAY)
        var done = false
        vm.save { done = true }
        assertTrue(done)
        val saved = repo.observeAll().first().single()
        assertEquals("Wake up", saved.label)
        assertEquals(ReminderKind.ALARM, saved.kind)
        assertEquals(6, saved.hour)
        assertEquals(45, saved.minute)
        assertEquals(ReminderRules.ALL_DAYS xor (1 shl 6), saved.daysMask)
        assertTrue(saved.enabled)
        assertEquals(5L, saved.createdAt)
        assertTrue(saved.id in scheduler.scheduled)
    }

    @Test
    fun editingKeepsEnabledStateAndVibrationSettings() = runTest {
        val id = repo.save(Reminder(0, "Old", ReminderKind.REMINDER, 8, 0, 127, false, false, "uri", 1L))
        val vm = ReminderEditorViewModel(repo, id)
        assertEquals("Old", vm.label)
        vm.onLabelChange("New")
        vm.save {}
        val saved = repo.get(id)!!
        assertEquals("New", saved.label)
        assertEquals(false, saved.enabled)
        assertEquals(false, saved.vibrate)
        assertEquals("uri", saved.soundUri)
    }

    @Test
    fun deleteRemovesAndCancels() = runTest {
        val id = repo.save(Reminder(0, "X", ReminderKind.REMINDER, 8, 0, 127, true, true, null, 1L))
        ReminderEditorViewModel(repo, id).delete {}
        assertNull(repo.get(id))
        assertTrue(id !in scheduler.scheduled)
    }

    @Test
    fun vibrationAndSoundArePersisted() = runTest {
        val vm = ReminderEditorViewModel(repo, null, now = LocalTime.of(9, 0))
        vm.setVibrate(false)
        vm.setSound("content://media/internal/audio/media/7")
        vm.save {}
        val saved = repo.observeAll().first().single()
        assertEquals(false, saved.vibrate)
        assertEquals("content://media/internal/audio/media/7", saved.soundUri)
    }

    @Test
    fun changingKindResetsTheSoundToDefault() {
        val vm = ReminderEditorViewModel(repo, null, now = LocalTime.of(9, 0))
        vm.setSound("content://x")
        vm.setKind(ReminderKind.ALARM)
        assertNull(vm.soundUri)
        vm.setSound("content://y")
        vm.setKind(ReminderKind.ALARM)
        assertEquals("content://y", vm.soundUri)
    }

    @Test
    fun editingLoadsSavedVibrationAndSound() = runTest {
        val id = repo.save(Reminder(0, "A", ReminderKind.ALARM, 8, 0, 127, true, false, "", 1L))
        val vm = ReminderEditorViewModel(repo, id)
        assertEquals(false, vm.vibrate)
        assertEquals("", vm.soundUri)
    }
}
