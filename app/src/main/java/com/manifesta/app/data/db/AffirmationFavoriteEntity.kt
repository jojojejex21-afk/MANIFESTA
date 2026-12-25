package com.manifesta.app.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "affirmation_favorites")
data class AffirmationFavoriteEntity(
    @PrimaryKey val affirmationId: String,
    val addedAt: Long
)

@Dao
interface AffirmationFavoriteDao {
    @Query("SELECT * FROM affirmation_favorites ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<AffirmationFavoriteEntity>>

    @Query("SELECT COUNT(*) FROM affirmation_favorites WHERE affirmationId = :id")
    suspend fun count(id: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: AffirmationFavoriteEntity)

    @Query("DELETE FROM affirmation_favorites WHERE affirmationId = :id")
    suspend fun delete(id: String)
}
