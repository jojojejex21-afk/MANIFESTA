package com.manifesta.app.data.affirmation

/** Afirmasi bawaan ada di string-array; id stabil berbasis urutan (daftar hanya boleh ditambah di akhir). */
object AffirmationRules {
    fun idFor(index: Int): String = "aff_" + (index + 1).toString().padStart(2, '0')

    fun indexOfId(id: String): Int? =
        id.removePrefix("aff_").toIntOrNull()?.minus(1)?.takeIf { id.startsWith("aff_") && it >= 0 }

    /** Afirmasi hari ini berganti tiap hari; [offset] dipakai tombol "yang lain". */
    fun indexFor(epochDay: Long, offset: Int, size: Int): Int =
        Math.floorMod(epochDay + offset, size.toLong()).toInt()
}
