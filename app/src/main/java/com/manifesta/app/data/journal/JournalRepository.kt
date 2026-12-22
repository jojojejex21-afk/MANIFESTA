package com.manifesta.app.data.journal

import com.manifesta.app.data.db.JournalDao
import com.manifesta.app.data.db.JournalEntryEntity
import com.manifesta.app.data.security.TextCipher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class JournalRepository(
    private val dao: JournalDao,
    private val cipher: TextCipher,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    /** Entri yang tidak bisa didekripsi (mis. kunci hilang) dilewati, bukan membuat aplikasi crash. */
    fun observe(type: JournalType): Flow<List<JournalEntry>> =
        dao.observeByType(type.name)
            .map { list -> list.mapNotNull { it.toDomain() } }
            .flowOn(dispatcher)

    /** Semua entri dari semua jenis (untuk cadangan). Entri yang gagal didekripsi dilewati. */
    suspend fun exportAll(): List<JournalEntry> = withContext(dispatcher) {
        dao.observeAll().first().mapNotNull { it.toDomain() }
    }

    /**
     * Menambahkan entri yang BELUM ada (jenis, waktu dibuat, judul, dan isi sama = dianggap sudah ada).
     * Tidak pernah menghapus atau mengubah entri yang sudah ada. Aman diulang. Mengembalikan jumlah yang ditambahkan.
     */
    suspend fun importMissing(entries: List<JournalEntry>): Int = withContext(dispatcher) {
        val seen = dao.observeAll().first().mapNotNull { it.toDomain() }.map { identity(it) }.toMutableSet()
        var imported = 0
        for (entry in entries) {
            if (!seen.add(identity(entry))) continue
            dao.insert(
                JournalEntryEntity(
                    type = entry.type.name,
                    titleCipher = cipher.encrypt(entry.title),
                    bodyCipher = cipher.encrypt(entry.body),
                    createdAt = entry.createdAt,
                    updatedAt = entry.updatedAt
                )
            )
            imported++
        }
        imported
    }

    private fun identity(entry: JournalEntry): String =
        listOf(entry.type.name, entry.createdAt.toString(), entry.title, entry.body).joinToString("\u0000")

    suspend fun get(id: Long): JournalEntry? = withContext(dispatcher) {
        dao.getById(id)?.toDomain()
    }

    suspend fun add(
        type: JournalType,
        title: String,
        body: String,
        now: Long = System.currentTimeMillis()
    ): Long = withContext(dispatcher) {
        dao.insert(
            JournalEntryEntity(
                type = type.name,
                titleCipher = cipher.encrypt(title),
                bodyCipher = cipher.encrypt(body),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun update(
        id: Long,
        title: String,
        body: String,
        now: Long = System.currentTimeMillis()
    ) = withContext(dispatcher) {
        val existing = dao.getById(id) ?: return@withContext
        dao.update(
            existing.copy(
                titleCipher = cipher.encrypt(title),
                bodyCipher = cipher.encrypt(body),
                updatedAt = now
            )
        )
    }

    suspend fun delete(id: Long) = withContext(dispatcher) { dao.deleteById(id) }

    private fun JournalEntryEntity.toDomain(): JournalEntry? {
        val journalType = JournalType.entries.firstOrNull { it.name == type } ?: return null
        return runCatching {
            JournalEntry(
                id = id,
                type = journalType,
                title = cipher.decrypt(titleCipher),
                body = cipher.decrypt(bodyCipher),
                createdAt = createdAt,
                updatedAt = updatedAt
            )
        }.getOrNull()
    }
}
