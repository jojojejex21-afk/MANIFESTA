package com.manifesta.app.ui.method369

import com.manifesta.app.data.journal.FakeCipher
import com.manifesta.app.data.journal.FakeMethod369Dao
import com.manifesta.app.data.method369.Method369Repository
import com.manifesta.app.data.method369.Method369Slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class Method369ViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val dao = FakeMethod369Dao()
    private val repo = Method369Repository(dao, FakeCipher(), dispatcher)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun adjustUpdatesTodayCounts() = runTest {
        val vm = Method369ViewModel(repo, today = 100)
        vm.adjust(Method369Slot.AFTERNOON, +1)
        vm.adjust(Method369Slot.AFTERNOON, +1)
        val log = repo.observeLogs().first().single()
        assertEquals(2, log.afternoon)
        assertEquals(100L, log.dayEpoch)
    }

    @Test
    fun intentionLoadsFromLatestAndSavesChanges() = runTest {
        repo.setIntention(99, "Old wish")
        val vm = Method369ViewModel(repo, today = 100)
        assertEquals("Old wish", vm.intention)
        vm.onIntentionChange("New wish")
        assertEquals("New wish", repo.observeLogs().first().first { it.dayEpoch == 100L }.intention)
    }
}
