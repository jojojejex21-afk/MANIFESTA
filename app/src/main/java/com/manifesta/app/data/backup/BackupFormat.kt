package com.manifesta.app.data.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

class BackupException(val reason: Reason) : Exception(reason.name) {
    enum class Reason { NOT_A_BACKUP, UNSUPPORTED_VERSION, WRONG_PASSPHRASE_OR_CORRUPT }
}

data class BackupEntry(
    val type: String,
    val title: String,
    val body: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class BackupContent(val exportedAt: Long, val entries: List<BackupEntry>)

/**
 * Isi cadangan sebelum dienkripsi: biner sederhana berprefiks panjang, tanpa library tambahan.
 * Versi 1 hanya memuat jurnal; versi berikutnya bisa menambah bagian lain.
 */
object BackupFormat {
    const val FORMAT_VERSION = 1
    private const val MAX_ENTRIES = 1_000_000
    private const val MAX_STRING_BYTES = 16_000_000

    fun encode(content: BackupContent): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeInt(FORMAT_VERSION)
            out.writeLong(content.exportedAt)
            out.writeInt(content.entries.size)
            content.entries.forEach { entry ->
                writeString(out, entry.type)
                writeString(out, entry.title)
                writeString(out, entry.body)
                out.writeLong(entry.createdAt)
                out.writeLong(entry.updatedAt)
            }
        }
        return bytes.toByteArray()
    }

    /** Melempar [BackupException] jika isinya rusak atau berasal dari versi yang tidak dikenal. */
    fun decode(bytes: ByteArray): BackupContent {
        try {
            val input = DataInputStream(ByteArrayInputStream(bytes))
            if (input.readInt() != FORMAT_VERSION) {
                throw BackupException(BackupException.Reason.UNSUPPORTED_VERSION)
            }
            val exportedAt = input.readLong()
            val count = input.readInt()
            if (count < 0 || count > MAX_ENTRIES) throw BackupException(BackupException.Reason.NOT_A_BACKUP)
            val entries = ArrayList<BackupEntry>(minOf(count, 1024))
            repeat(count) {
                entries.add(
                    BackupEntry(
                        type = readString(input),
                        title = readString(input),
                        body = readString(input),
                        createdAt = input.readLong(),
                        updatedAt = input.readLong()
                    )
                )
            }
            if (input.available() != 0) throw BackupException(BackupException.Reason.NOT_A_BACKUP)
            return BackupContent(exportedAt, entries)
        } catch (e: IOException) {
            throw BackupException(BackupException.Reason.NOT_A_BACKUP)
        }
    }

    private fun writeString(out: DataOutputStream, value: String) {
        val data = value.toByteArray(Charsets.UTF_8)
        out.writeInt(data.size)
        out.write(data)
    }

    private fun readString(input: DataInputStream): String {
        val length = input.readInt()
        if (length < 0 || length > MAX_STRING_BYTES || length > input.available()) {
            throw BackupException(BackupException.Reason.NOT_A_BACKUP)
        }
        val data = ByteArray(length)
        input.readFully(data)
        return String(data, Charsets.UTF_8)
    }
}
