package com.manifesta.app.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "challenge_runs")
data class ChallengeRunEntity(
    @PrimaryKey val challengeId: String,
    val startDay: Long
)

@Entity(tableName = "challenge_days", primaryKeys = ["challengeId", "day"])
data class ChallengeDayEntity(
    val challengeId: String,
    val day: Int,
    val completedAt: Long
)

@Dao
interface ChallengeDao {
    @Query("SELECT * FROM challenge_runs WHERE challengeId = :id")
    fun observeRun(id: String): Flow<ChallengeRunEntity?>

    @Query("SELECT * FROM challenge_days WHERE challengeId = :id")
    fun observeDays(id: String): Flow<List<ChallengeDayEntity>>

    @Query("SELECT * FROM challenge_runs WHERE challengeId = :id")
    suspend fun getRun(id: String): ChallengeRunEntity?

    @Upsert
    suspend fun upsertRun(run: ChallengeRunEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDay(day: ChallengeDayEntity)

    @Query("DELETE FROM challenge_days WHERE challengeId = :id AND day = :day")
    suspend fun deleteDay(id: String, day: Int)

    @Query("DELETE FROM challenge_days WHERE challengeId = :id")
    suspend fun clearDays(id: String)

    @Query("DELETE FROM challenge_runs WHERE challengeId = :id")
    suspend fun deleteRun(id: String)
}
