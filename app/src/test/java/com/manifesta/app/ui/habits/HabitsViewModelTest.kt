package com.manifesta.app.ui.habits

import com.manifesta.app.data.habits.HabitRepository
import com.manifesta.app.data.journal.FakeCipher
import com.manifesta.app.data.journal.FakeHabitDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HabitsViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repo = HabitRepository(FakeHabitDao(), FakeCipher(), dispatcher)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun addCheckRenameAndDelete() = runTest {
        val vm = HabitsViewModel(repo, today = 100)
        vm.add("Read")
        val id = repo.observeHabits().first().single().id
        vm.setDone(id, 100, true)
        assertEquals(setOf(100L), repo.observeHabits().first().single().doneDays)
        vm.rename(id, "Read daily")
        assertEquals("Read daily", repo.observeHabits().first().single().name)
        vm.delete(id)
        assertTrue(repo.observeHabits().first().isEmpty())
    }
}
