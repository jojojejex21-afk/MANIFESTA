package com.manifesta.app.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Pengingat atau alarm. Label sengaja tidak dienkripsi karena harus tampil di notifikasi
 * (termasuk di layar kunci) dan dibaca penerima alarm saat aplikasi tidak terbuka.
 * daysMask: bit 0 = Senin ... bit 6 = Minggu; 0 = sekali saja.
 * nextTriggerAt: waktu picu terjadwal berikutnya (epoch ms), 0 = tidak terjadwal. Dipakai setelah
 * restart untuk membedakan alarm yang masih akan datang dari yang terlewat saat HP mati.
 */
@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val kind: String,
    val hour: Int,
    val minute: Int,
    val daysMask: Int,
    val enabled: Boolean,
    val vibrate: Boolean,
    val soundUri: String?,
    val createdAt: Long,
    val nextTriggerAt: Long
)

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getById(id: Long): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE enabled = 1")
    suspend fun getEnabled(): List<ReminderEntity>

    @Insert
    suspend fun insert(entity: ReminderEntity): Long

    @Update
    suspend fun update(entity: ReminderEntity)

    @Query("UPDATE reminders SET nextTriggerAt = :at WHERE id = :id")
    suspend fun setNextTrigger(id: Long, at: Long)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Long)
}
