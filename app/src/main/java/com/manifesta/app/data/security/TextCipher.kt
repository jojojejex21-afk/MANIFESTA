package com.manifesta.app.data.security

/** Enkripsi teks untuk data pribadi (judul dan isi jurnal). */
interface TextCipher {
    fun encrypt(plain: String): String
    fun decrypt(cipherText: String): String
}
