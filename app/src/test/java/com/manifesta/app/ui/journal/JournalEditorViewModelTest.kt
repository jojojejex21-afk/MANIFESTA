package com.manifesta.app.ui.journal

import com.manifesta.app.data.journal.FakeCipher
import com.manifesta.app.data.journal.FakeJournalDao
import com.manifesta.app.data.journal.JournalRepository
import com.manifesta.app.data.journal.JournalType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
class JournalEditorViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val dao = FakeJournalDao()
    private val repo = JournalRepository(dao, FakeCipher(), dispatcher)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun newEditor(id: Long? = null) =
        JournalEditorViewModel(repo, JournalType.MANIFESTATION, id)

    @Test
    fun blankNewEntryIsNotSaved() {
        var done = false
        newEditor().save { done = true }
        assertTrue(done)
        assertTrue(dao.raw.isEmpty())
    }

    @Test
    fun savingTwiceUpdatesInsteadOfDuplicating() {
        val vm = newEditor()
        vm.onTitleChange("  My goal  ")
        vm.onBodyChange("I am becoming it")
        vm.save {}
        vm.onBodyChange("I became it")
        vm.save {}
        assertEquals(1, dao.raw.size)
    }

    @Test
    fun existingEntryLoadsAndIsUpdated() = runTest {
        val id = repo.add(JournalType.MANIFESTATION, "Title", "Body", now = 5L)
        val vm = newEditor(id)
        assertEquals("Title", vm.title)
        assertEquals("Body", vm.body)
        vm.onBodyChange("Changed")
        vm.save {}
        assertEquals("Changed", repo.get(id)!!.body)
    }

    @Test
    fun deleteRemovesEntry() = runTest {
        val id = repo.add(JournalType.MANIFESTATION, "Title", "Body", now = 5L)
        var done = false
        newEditor(id).delete { done = true }
        assertTrue(done)
        assertNull(repo.get(id))
    }
}
