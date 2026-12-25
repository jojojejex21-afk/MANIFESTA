package com.manifesta.app.ui.navigation

import com.manifesta.app.data.challenge.ChallengeType
import com.manifesta.app.data.journal.JournalType
import com.manifesta.app.ui.journal.journalTypeForFeature

/** Rute di luar navigasi bawah. */
object Routes {
    const val SETTINGS = "settings"
    const val BACKUP = "backup"
    const val AFFIRMATIONS = "affirmations"
    const val METHOD369 = "method369"
    const val GOALS = "goals"
    const val BREATHING = "breathing"
    const val FREQUENCY = "frequency"
    const val KETERTARIKAN = "ketertarikan"
    const val MOOD = "mood"
    const val CALENDAR = "calendar"
    const val REMINDERS = "reminders"
    const val REMINDER_EDIT = "reminders/edit?$ARG_ID={$ARG_ID}"
    const val HABITS = "habits"
    const val RITUAL = "ritual"
    const val ACADEMY = "academy"
    const val ACADEMY_LESSON = "academy/{index}"
    const val GUIDE = "guide"
    const val GUIDE_ITEM = "guide/{index}"
    const val VISUALIZATIONS = "visualizations"
    const val ARG_INDEX = "index"
    const val VISUALIZATION = "visualizations/{$ARG_INDEX}"
    const val CHALLENGE = "challenge/{$ARG_TYPE}"
    const val GOAL_PROGRESS = "goal_progress"

    const val ARG_TYPE = "type"
    const val ARG_ID = "id"
    const val JOURNAL_LIST = "journal/{$ARG_TYPE}"
    const val GOAL_EDIT = "goals/edit?$ARG_ID={$ARG_ID}"
    const val JOURNAL_EDIT = "journal/{$ARG_TYPE}/edit?$ARG_ID={$ARG_ID}"

    fun academyLesson(index: Int) = "academy/$index"

    fun guideItem(index: Int) = "guide/$index"

    fun visualization(index: Int) = "visualizations/$index"

    fun challenge(type: ChallengeType) = "challenge/${type.name}"

    fun challengeTypeFrom(arg: String?): ChallengeType =
        ChallengeType.entries.firstOrNull { it.name == arg } ?: ChallengeType.SEVEN

    fun reminderEdit(id: Long? = null) = "reminders/edit" + (id?.let { "?$ARG_ID=$it" } ?: "")

    fun goalEdit(id: Long? = null) = "goals/edit" + (id?.let { "?$ARG_ID=$it" } ?: "")

    fun journalList(type: JournalType) = "journal/${type.name}"

    fun journalEdit(type: JournalType, id: Long? = null) =
        "journal/${type.name}/edit" + (id?.let { "?$ARG_ID=$it" } ?: "")

    /** Rute untuk fitur yang sudah aktif; null jika fitur belum tersedia. */
    fun forFeature(featureId: String): String? {
        journalTypeForFeature(featureId)?.let { return journalList(it) }
        return when (featureId) {
            "affirmations", "today_affirmation" -> AFFIRMATIONS
            "method369" -> METHOD369
            "goals" -> GOALS
            "breathing" -> BREATHING
            "frequency_audio" -> FREQUENCY
            "ketertarikan" -> KETERTARIKAN
            "mood" -> MOOD
            "visualization" -> VISUALIZATIONS
            "habit" -> HABITS
            "calendar" -> CALENDAR
            "today_reminder" -> REMINDERS
            "ritual", "today_ritual" -> RITUAL
            "academy" -> ACADEMY
            "loa" -> GUIDE
            "challenge7" -> challenge(ChallengeType.SEVEN)
            "challenge30" -> challenge(ChallengeType.THIRTY)
            "goal_progress" -> GOAL_PROGRESS
            else -> null
        }
    }

    fun journalTypeFrom(arg: String?): JournalType =
        JournalType.entries.firstOrNull { it.name == arg } ?: JournalType.MANIFESTATION
}
