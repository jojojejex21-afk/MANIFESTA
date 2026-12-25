package com.manifesta.app.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Satu baris per hari (epoch day). Niat/afirmasi yang ditulis disimpan terenkripsi. */
@Entity(tableName = "method369_logs")
data class Method369Entity(
    @PrimaryKey val dayEpoch: Long,
    val intentionCipher: String,
    val morning: Int,
    val afternoon: Int,
    val evening: Int
)

@Dao
interface Method369Dao {
    @Query("SELECT * FROM method369_logs ORDER BY dayEpoch DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<Method369Entity>>

    @Query("SELECT * FROM method369_logs WHERE dayEpoch = :day")
    suspend fun getDay(day: Long): Method369Entity?

    @Query("SELECT * FROM method369_logs ORDER BY dayEpoch DESC LIMIT 1")
    suspend fun getLatest(): Method369Entity?

    @Upsert
    suspend fun upsert(entity: Method369Entity)
}
