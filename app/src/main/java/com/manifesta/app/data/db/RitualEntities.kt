package com.manifesta.app.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Teks langkah ritual disimpan terenkripsi. period = MORNING atau EVENING. */
@Entity(tableName = "ritual_steps")
data class RitualStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val period: String,
    val textCipher: String,
    val position: Int
)

/** Satu baris = langkah [stepId] selesai pada hari [day] (epoch day). */
@Entity(tableName = "ritual_logs", primaryKeys = ["stepId", "day"])
data class RitualLogEntity(
    val stepId: Long,
    val day: Long
)

@Dao
interface RitualDao {
    @Query("SELECT * FROM ritual_steps ORDER BY position ASC, id ASC")
    fun observeSteps(): Flow<List<RitualStepEntity>>

    @Query("SELECT * FROM ritual_logs")
    fun observeAllLogs(): Flow<List<RitualLogEntity>>

    @Query("SELECT * FROM ritual_logs WHERE day = :day")
    fun observeLogsForDay(day: Long): Flow<List<RitualLogEntity>>

    @Insert
    suspend fun insertStep(step: RitualStepEntity): Long

    @Query("SELECT COALESCE(MAX(position), -1) FROM ritual_steps WHERE period = :period")
    suspend fun maxPosition(period: String): Int

    @Query("DELETE FROM ritual_steps WHERE id = :id")
    suspend fun deleteStep(id: Long)

    @Query("DELETE FROM ritual_logs WHERE stepId = :stepId")
    suspend fun deleteLogsForStep(stepId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLog(log: RitualLogEntity)

    @Query("DELETE FROM ritual_logs WHERE stepId = :stepId AND day = :day")
    suspend fun deleteLog(stepId: Long, day: Long)
}
