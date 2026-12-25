package com.manifesta.app.data.learning

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Menyimpan id pelajaran yang sudah selesai. Tidak sensitif, jadi tidak memakai database. */
interface LessonProgressStore {
    val completed: Flow<Set<String>>
    fun setCompleted(id: String, done: Boolean)
}

class SharedPrefsLessonProgressStore(context: Context) : LessonProgressStore {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val state = MutableStateFlow(load())

    override val completed: Flow<Set<String>> = state

    override fun setCompleted(id: String, done: Boolean) {
        val next = if (done) state.value + id else state.value - id
        prefs.edit().putStringSet(KEY, next).apply()
        state.value = next
    }

    // getStringSet mengembalikan set yang tidak boleh diubah, jadi disalin.
    private fun load(): Set<String> = prefs.getStringSet(KEY, emptySet())?.toSet() ?: emptySet()

    private companion object {
        const val PREFS = "manifesta_learning"
        const val KEY = "completed_lessons"
    }
}

object LessonRules {
    fun academyId(index: Int): String = "academy_${index + 1}"

    fun completedCount(completed: Set<String>, total: Int): Int =
        (0 until total).count { academyId(it) in completed }
}
