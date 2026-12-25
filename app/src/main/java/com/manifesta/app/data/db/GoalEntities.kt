package com.manifesta.app.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Judul dan catatan tujuan disimpan terenkripsi. */
@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titleCipher: String,
    val noteCipher: String,
    val targetDay: Long?,
    val createdAt: Long,
    val completedAt: Long?
)

@Entity(
    tableName = "goal_milestones",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId")]
)
data class GoalMilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val textCipher: String,
    val done: Boolean,
    val position: Int
)

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals")
    fun observeGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goal_milestones ORDER BY position ASC, id ASC")
    fun observeMilestones(): Flow<List<GoalMilestoneEntity>>

    @Query("SELECT * FROM goal_milestones WHERE goalId = :goalId ORDER BY position ASC, id ASC")
    suspend fun observeMilestonesOnce(goalId: Long): List<GoalMilestoneEntity>

    @Query("SELECT * FROM goals WHERE id = :id")
    suspend fun getGoal(id: Long): GoalEntity?

    @Insert
    suspend fun insertGoal(goal: GoalEntity): Long

    @Update
    suspend fun updateGoal(goal: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoal(id: Long)

    @Insert
    suspend fun insertMilestones(items: List<GoalMilestoneEntity>)

    @Insert
    suspend fun insertMilestone(item: GoalMilestoneEntity): Long

    @Query("UPDATE goal_milestones SET done = :done WHERE id = :id")
    suspend fun setMilestoneDone(id: Long, done: Boolean)

    @Query("DELETE FROM goal_milestones WHERE id = :id")
    suspend fun deleteMilestone(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) FROM goal_milestones WHERE goalId = :goalId")
    suspend fun maxPosition(goalId: Long): Int
}
