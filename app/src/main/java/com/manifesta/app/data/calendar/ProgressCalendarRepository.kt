package com.manifesta.app.data.calendar

import com.manifesta.app.data.db.HabitDao
import com.manifesta.app.data.db.JournalDao
import com.manifesta.app.data.db.Method369Dao
import com.manifesta.app.data.db.MoodDao
import com.manifesta.app.data.db.RitualDao
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.time.ZoneId

/** Hanya membaca tabel yang sudah ada; tidak mendekripsi isi apa pun. */
class ProgressCalendarRepository(
    private val habitDao: HabitDao,
    private val ritualDao: RitualDao,
    private val method369Dao: Method369Dao,
    private val moodDao: MoodDao,
    private val journalDao: JournalDao,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    fun observeActivity(): Flow<Map<Long, DayActivity>> =
        combine(
            habitDao.observeLogs(),
            ritualDao.observeAllLogs(),
            method369Dao.observeRecent(MAX_ROWS),
            moodDao.observeRecent(MAX_ROWS),
            journalDao.observeAll()
        ) { habitLogs, ritualLogs, method369, mood, journal ->
            ActivityRules.merge(
                habitDays = habitLogs.map { it.day },
                ritualDays = ritualLogs.map { it.day },
                method369 = method369.associate { it.dayEpoch to (it.morning + it.afternoon + it.evening) },
                moodTimes = mood.map { it.createdAt },
                journalTimes = journal.map { it.createdAt },
                zone = zone
            )
        }.flowOn(dispatcher)

    private companion object {
        const val MAX_ROWS = 3650
    }
}
