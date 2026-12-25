package com.manifesta.app.ui.challenge

import com.manifesta.app.data.challenge.ChallengeRepository
import com.manifesta.app.data.challenge.ChallengeType
import com.manifesta.app.data.journal.FakeChallengeDao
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChallengeViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repo = ChallengeRepository(FakeChallengeDao(), dispatcher)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun startThenCompleteTodayThenReset() = runTest {
        val vm = ChallengeViewModel(repo, ChallengeType.SEVEN, today = 200)
        vm.start()
        vm.setDayDone(1, true)
        var progress = repo.observeProgress(ChallengeType.SEVEN).first()
        assertEquals(200L, progress.startDay)
        assertEquals(setOf(1), progress.doneDays)
        vm.reset()
        progress = repo.observeProgress(ChallengeType.SEVEN).first()
        assertNull(progress.startDay)
    }

    @Test
    fun cannotCompleteFutureDay() = runTest {
        val vm = ChallengeViewModel(repo, ChallengeType.THIRTY, today = 200)
        vm.start()
        vm.setDayDone(5, true)
        assertEquals(emptySet<Int>(), repo.observeProgress(ChallengeType.THIRTY).first().doneDays)
    }
}
