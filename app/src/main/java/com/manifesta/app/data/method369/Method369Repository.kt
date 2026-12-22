package com.manifesta.app.data.method369

import com.manifesta.app.data.db.Method369Dao
import com.manifesta.app.data.db.Method369Entity
import com.manifesta.app.data.security.TextCipher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class Method369Repository(
    private val dao: Method369Dao,
    private val cipher: TextCipher,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    // Membuat baca-ubah-tulis berurutan agar ketukan cepat tidak saling menimpa.
    private val mutex = Mutex()

    fun observeLogs(limit: Int = 400): Flow<List<Method369Log>> =
        dao.observeRecent(limit)
            .map { list -> list.map { it.toDomain() } }
            .flowOn(dispatcher)

    suspend fun adjust(day: Long, slot: Method369Slot, delta: Int) = withContext(dispatcher) {
        mutex.withLock {
            val base = dao.getDay(day) ?: newRow(day)
            fun bump(value: Int) = (value + delta).coerceIn(0, slot.target)
            dao.upsert(
                when (slot) {
                    Method369Slot.MORNING -> base.copy(morning = bump(base.morning))
                    Method369Slot.AFTERNOON -> base.copy(afternoon = bump(base.afternoon))
                    Method369Slot.EVENING -> base.copy(evening = bump(base.evening))
                }
            )
        }
    }

    suspend fun setIntention(day: Long, text: String) = withContext(dispatcher) {
        mutex.withLock {
            val base = dao.getDay(day) ?: newRow(day)
            dao.upsert(base.copy(intentionCipher = cipher.encrypt(text)))
        }
    }

    /** Hari baru mewarisi niat terakhir supaya pengguna tidak mengetik ulang. */
    private suspend fun newRow(day: Long): Method369Entity {
        val carried = dao.getLatest()?.intentionCipher ?: cipher.encrypt("")
        return Method369Entity(day, carried, 0, 0, 0)
    }

    private fun Method369Entity.toDomain() = Method369Log(
        dayEpoch = dayEpoch,
        intention = runCatching { cipher.decrypt(intentionCipher) }.getOrDefault(""),
        morning = morning,
        afternoon = afternoon,
        evening = evening
    )
}
