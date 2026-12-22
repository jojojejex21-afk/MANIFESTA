package com.manifesta.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        JournalEntryEntity::class,
        Method369Entity::class,
        AffirmationFavoriteEntity::class,
        GoalEntity::class,
        GoalMilestoneEntity::class,
        MoodEntryEntity::class,
        ChallengeRunEntity::class,
        ChallengeDayEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        RitualStepEntity::class,
        RitualLogEntity::class,
        ReminderEntity::class
    ],
    version = 9,
    exportSchema = true
)
abstract class ManifestaDatabase : RoomDatabase() {
    abstract fun journalDao(): JournalDao
    abstract fun method369Dao(): Method369Dao
    abstract fun affirmationFavoriteDao(): AffirmationFavoriteDao
    abstract fun goalDao(): GoalDao
    abstract fun moodDao(): MoodDao
    abstract fun challengeDao(): ChallengeDao
    abstract fun habitDao(): HabitDao
    abstract fun ritualDao(): RitualDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        /** Menambah tabel 369 Tracker dan favorit afirmasi tanpa menyentuh data jurnal. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `method369_logs` (" +
                        "`dayEpoch` INTEGER NOT NULL, " +
                        "`intentionCipher` TEXT NOT NULL, " +
                        "`morning` INTEGER NOT NULL, " +
                        "`afternoon` INTEGER NOT NULL, " +
                        "`evening` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`dayEpoch`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `affirmation_favorites` (" +
                        "`affirmationId` TEXT NOT NULL, " +
                        "`addedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`affirmationId`))"
                )
            }
        }

        /** Menambah tabel tujuan dan langkah-langkahnya. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `goals` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`titleCipher` TEXT NOT NULL, " +
                        "`noteCipher` TEXT NOT NULL, " +
                        "`targetDay` INTEGER, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`completedAt` INTEGER)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `goal_milestones` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`goalId` INTEGER NOT NULL, " +
                        "`textCipher` TEXT NOT NULL, " +
                        "`done` INTEGER NOT NULL, " +
                        "`position` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`goalId`) REFERENCES `goals`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_goal_milestones_goalId` " +
                        "ON `goal_milestones` (`goalId`)"
                )
            }
        }

        /** Menambah tabel check-in suasana hati. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mood_entries` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`level` INTEGER NOT NULL, " +
                        "`noteCipher` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
            }
        }

        /** Menambah tabel tantangan 7 dan 30 hari. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `challenge_runs` (" +
                        "`challengeId` TEXT NOT NULL, " +
                        "`startDay` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`challengeId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `challenge_days` (" +
                        "`challengeId` TEXT NOT NULL, " +
                        "`day` INTEGER NOT NULL, " +
                        "`completedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`challengeId`, `day`))"
                )
            }
        }

        /** Menambah tabel kebiasaan dan catatan harian kebiasaan. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habits` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`nameCipher` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habit_logs` (" +
                        "`habitId` INTEGER NOT NULL, " +
                        "`day` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`habitId`, `day`))"
                )
            }
        }

        /** Menambah tabel langkah ritual harian dan catatan penyelesaiannya. */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `ritual_steps` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`period` TEXT NOT NULL, " +
                        "`textCipher` TEXT NOT NULL, " +
                        "`position` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `ritual_logs` (" +
                        "`stepId` INTEGER NOT NULL, " +
                        "`day` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`stepId`, `day`))"
                )
            }
        }

        /** Menambah tabel pengingat dan alarm. */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reminders` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`label` TEXT NOT NULL, " +
                        "`kind` TEXT NOT NULL, " +
                        "`hour` INTEGER NOT NULL, " +
                        "`minute` INTEGER NOT NULL, " +
                        "`daysMask` INTEGER NOT NULL, " +
                        "`enabled` INTEGER NOT NULL, " +
                        "`vibrate` INTEGER NOT NULL, " +
                        "`soundUri` TEXT, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
            }
        }

        /** Menambah waktu picu berikutnya ke tabel pengingat. */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `reminders` ADD COLUMN `nextTriggerAt` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun build(context: Context): ManifestaDatabase =
            Room.databaseBuilder(context, ManifestaDatabase::class.java, "manifesta.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                .build()
    }
}
