package com.manifesta.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Judul dan isi disimpan terenkripsi (Base64). */
@Entity(
    tableName = "journal_entries",
    indices = [Index("type"), Index("createdAt")]
)
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val titleCipher: String,
    val bodyCipher: String,
    val createdAt: Long,
    val updatedAt: Long
)
