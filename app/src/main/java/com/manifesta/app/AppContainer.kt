package com.manifesta.app

import android.content.Context
import com.manifesta.app.data.affirmation.AffirmationRepository
import com.manifesta.app.data.challenge.ChallengeRepository
import com.manifesta.app.data.backup.BackupService
import com.manifesta.app.data.calendar.ProgressCalendarRepository
import com.manifesta.app.data.db.ManifestaDatabase
import com.manifesta.app.data.goals.GoalRepository
import com.manifesta.app.data.habits.HabitRepository
import com.manifesta.app.data.journal.JournalRepository
import com.manifesta.app.data.learning.LessonProgressStore
import com.manifesta.app.data.learning.SharedPrefsLessonProgressStore
import com.manifesta.app.data.method369.Method369Repository
import com.manifesta.app.data.mood.MoodRepository
import com.manifesta.app.data.reminders.ReminderRepository
import com.manifesta.app.data.ritual.RitualRepository
import com.manifesta.app.reminders.AndroidReminderScheduler
import com.manifesta.app.data.security.JournalLockSettings
import com.manifesta.app.data.security.JournalLockState
import com.manifesta.app.data.security.KeystoreTextCipher
import com.manifesta.app.data.security.SharedPrefsJournalLockSettings
import com.manifesta.app.data.security.TextCipher

/** Dependency sederhana tanpa framework DI; dibuat lazy agar startup tetap cepat. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: ManifestaDatabase by lazy { ManifestaDatabase.build(appContext) }
    private val textCipher: TextCipher by lazy { KeystoreTextCipher() }

    val journalRepository: JournalRepository by lazy {
        JournalRepository(database.journalDao(), textCipher)
    }
    val method369Repository: Method369Repository by lazy {
        Method369Repository(database.method369Dao(), textCipher)
    }
    val goalRepository: GoalRepository by lazy {
        GoalRepository(database.goalDao(), textCipher)
    }
    val moodRepository: MoodRepository by lazy {
        MoodRepository(database.moodDao(), textCipher)
    }
    val challengeRepository: ChallengeRepository by lazy {
        ChallengeRepository(database.challengeDao())
    }
    val lessonProgressStore: LessonProgressStore by lazy {
        SharedPrefsLessonProgressStore(appContext)
    }
    val habitRepository: HabitRepository by lazy {
        HabitRepository(database.habitDao(), textCipher)
    }
    val ritualRepository: RitualRepository by lazy {
        RitualRepository(database.ritualDao(), textCipher)
    }
    val progressCalendarRepository: ProgressCalendarRepository by lazy {
        ProgressCalendarRepository(
            habitDao = database.habitDao(),
            ritualDao = database.ritualDao(),
            method369Dao = database.method369Dao(),
            moodDao = database.moodDao(),
            journalDao = database.journalDao()
        )
    }
    val reminderRepository: ReminderRepository by lazy {
        ReminderRepository(database.reminderDao(), AndroidReminderScheduler(appContext))
    }
    val journalLockSettings: JournalLockSettings by lazy { SharedPrefsJournalLockSettings(appContext) }
    val journalLock: JournalLockState by lazy { JournalLockState() }
    val backupService: BackupService by lazy { BackupService(journalRepository) }
    val affirmationRepository: AffirmationRepository by lazy {
        AffirmationRepository(database.affirmationFavoriteDao())
    }
}
