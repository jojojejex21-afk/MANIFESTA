package com.manifesta.app.ui.ritual

import com.manifesta.app.data.journal.FakeCipher
import com.manifesta.app.data.journal.FakeRitualDao
import com.manifesta.app.data.ritual.RitualPeriod
import com.manifesta.app.data.ritual.RitualRepository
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
class RitualViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repo = RitualRepository(FakeRitualDao(), FakeCipher(), dispatcher)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun newViewModel(initial: RitualPeriod = RitualPeriod.MORNING) =
        RitualViewModel(repo, today = 50, initialPeriod = initial)

    @Test
    fun addStepGoesToSelectedPeriodAndCanBeChecked() = runTest {
        val vm = newViewModel()
        vm.addStep("Stretch")
        vm.selectPeriod(RitualPeriod.EVENING)
        vm.addStep("Read")
        val all = repo.observeDay(50).first()
        assertEquals(RitualPeriod.MORNING, all.first { it.text == "Stretch" }.period)
        assertEquals(RitualPeriod.EVENING, all.first { it.text == "Read" }.period)
        val id = all.first { it.text == "Stretch" }.id
        vm.setDone(id, true)
        assertTrue(repo.observeDay(50).first().first { it.id == id }.done)
    }

    @Test
    fun stepsFlowShowsOnlySelectedPeriod() = runTest {
        repo.addStep(RitualPeriod.MORNING, "M")
        repo.addStep(RitualPeriod.EVENING, "E")
        val vm = newViewModel(RitualPeriod.EVENING)
        assertEquals(listOf("E"), vm.steps.first { it != null }!!.map { it.text })
        vm.selectPeriod(RitualPeriod.MORNING)
        assertEquals(listOf("M"), vm.steps.first { it != null }!!.map { it.text })
    }

    @Test
    fun suggestionsAreAddedInOrder() = runTest {
        val vm = newViewModel()
        vm.addSuggestions(listOf("One", "Two", "Three"))
        val morning = repo.observeDay(50).first().filter { it.period == RitualPeriod.MORNING }
        assertEquals(listOf("One", "Two", "Three"), morning.map { it.text })
    }

    @Test
    fun deleteRemovesStep() = runTest {
        val vm = newViewModel()
        vm.addStep("Temp")
        val id = repo.observeDay(50).first().single().id
        vm.deleteStep(id)
        assertTrue(repo.observeDay(50).first().isEmpty())
    }
}
