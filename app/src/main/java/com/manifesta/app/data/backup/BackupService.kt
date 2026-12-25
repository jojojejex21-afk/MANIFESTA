package com.manifesta.app.data.backup

import com.manifesta.app.data.journal.JournalEntry
import com.manifesta.app.data.journal.JournalRepository
import com.manifesta.app.data.journal.JournalType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BackupFile(val bytes: ByteArray, val entryCount: Int)

data class RestoreSummary(val imported: Int, val alreadyPresent: Int)

/**
 * Cadangan hanya memuat jurnal. Memulihkan bersifat PENGGABUNGAN: hanya menambah entri yang belum ada,
 * tidak pernah menghapus atau menimpa. Kata sandi salah terdeteksi sebelum database disentuh sama sekali.
 */
class BackupService(
    private val journals: JournalRepository,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val iterations: Int = BackupCrypto.DEFAULT_ITERATIONS
) {
    suspend fun createBackup(passphrase: CharArray): BackupFile {
        val entries = journals.exportAll()
        val payload = BackupFormat.encode(
            BackupContent(
                exportedAt = clock(),
                entries = entries.map {
                    BackupEntry(it.type.name, it.title, it.body, it.createdAt, it.updatedAt)
                }
            )
        )
        // Penurunan kunci PBKDF2 berat; jangan di thread utama.
        val bytes = withContext(Dispatchers.Default) { BackupCrypto.encrypt(payload, passphrase, iterations) }
        return BackupFile(bytes, entries.size)
    }

    /** Melempar [BackupException] jika berkas bukan cadangan, versi baru, atau kata sandi salah. */
    suspend fun restore(file: ByteArray, passphrase: CharArray): RestoreSummary {
        val payload = withContext(Dispatchers.Default) { BackupCrypto.decrypt(file, passphrase) }
        val content = BackupFormat.decode(payload)
        val valid = content.entries.mapNotNull { entry ->
            JournalType.entries.firstOrNull { it.name == entry.type }?.let { type ->
                JournalEntry(0L, type, entry.title, entry.body, entry.createdAt, entry.updatedAt)
            }
        }
        val imported = journals.importMissing(valid)
        return RestoreSummary(imported = imported, alreadyPresent = valid.size - imported)
    }
}
