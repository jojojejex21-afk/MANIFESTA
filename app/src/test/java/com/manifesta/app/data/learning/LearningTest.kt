package com.manifesta.app.data.learning

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test

class LessonRulesTest {
    @Test
    fun academyIdsAreStable() {
        assertEquals("academy_1", LessonRules.academyId(0))
        assertEquals("academy_6", LessonRules.academyId(5))
    }

    @Test
    fun completedCountOnlyCountsLessonsInRange() {
        val completed = setOf("academy_1", "academy_3", "academy_99", "other")
        assertEquals(2, LessonRules.completedCount(completed, total = 6))
        assertEquals(1, LessonRules.completedCount(completed, total = 2))
        assertEquals(0, LessonRules.completedCount(emptySet(), total = 6))
    }
}

/** Dipakai juga oleh test ViewModel. */
internal class InMemoryLessonProgressStore : LessonProgressStore {
    private val state = MutableStateFlow<Set<String>>(emptySet())
    override val completed: Flow<Set<String>> = state
    val current: Set<String> get() = state.value

    override fun setCompleted(id: String, done: Boolean) {
        state.value = if (done) state.value + id else state.value - id
    }
}
