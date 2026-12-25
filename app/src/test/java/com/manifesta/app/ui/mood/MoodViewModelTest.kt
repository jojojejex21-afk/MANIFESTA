package com.manifesta.app.ui.mood

import com.manifesta.app.data.journal.FakeCipher
import com.manifesta.app.data.journal.FakeMoodDao
import com.manifesta.app.data.mood.MoodRepository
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
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class MoodViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val dao = FakeMoodDao()
    private val repo = MoodRepository(dao, FakeCipher(), dispatcher)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun newViewModel() = MoodViewModel(repo, ZoneOffset.UTC, today = 100)

    @Test
    fun saveWithoutSelectionDoesNothing() {
        newViewModel().save()
        assertTrue(dao.raw.isEmpty())
    }

    @Test
    fun saveStoresCheckInAndResetsForm() = runTest {
        val vm = newViewModel()
        vm.select(4)
        vm.onNoteChange("  Good day  ")
        vm.save()
        val saved = repo.observeRecent().first().single()
        assertEquals(4, saved.level)
        assertEquals("Good day", saved.note)
        assertNull(vm.selectedLevel)
        assertEquals("", vm.note)
    }

    @Test
    fun deleteRemovesEntry() = runTest {
        val id = repo.add(3, "x", now = 1L)
        newViewModel().delete(id)
        assertTrue(repo.observeRecent().first().isEmpty())
    }
}
