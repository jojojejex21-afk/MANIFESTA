package com.manifesta.app.ui.learning

import com.manifesta.app.data.learning.InMemoryLessonProgressStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AcademyViewModelTest {
    private val store = InMemoryLessonProgressStore()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun markingAndUnmarkingLessonsUpdatesTheStore() {
        val vm = AcademyViewModel(store)
        vm.setCompleted(0, true)
        vm.setCompleted(2, true)
        assertEquals(setOf("academy_1", "academy_3"), store.current)
        vm.setCompleted(0, false)
        assertEquals(setOf("academy_3"), store.current)
    }
}
