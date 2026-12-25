package com.manifesta.app.data.journal

/** Jenis catatan. Scripting dan Gratitude Journal berbagi tabel yang sama. */
enum class JournalType { MANIFESTATION, SCRIPTING, GRATITUDE }

data class JournalEntry(
    val id: Long,
    val type: JournalType,
    val title: String,
    val body: String,
    val createdAt: Long,
    val updatedAt: Long
)
