package com.manifesta.app.data.backup

import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Berkas cadangan: "MNFB" + versi (1 byte) + iterasi (4 byte) + salt (16) + IV (12) + ciphertext AES-256-GCM.
 * Kunci diturunkan dari kata sandi dengan PBKDF2-HMAC-SHA256. Seluruh header ikut diautentikasi (AAD),
 * jadi perubahan sekecil apa pun pada header atau isi membuat dekripsi gagal.
 */
object BackupCrypto {
    private val MAGIC = byteArrayOf(0x4D, 0x4E, 0x46, 0x42) // "MNFB"
    const val VERSION = 1
    const val DEFAULT_ITERATIONS = 200_000
    private const val MAX_ITERATIONS = 10_000_000
    private const val SALT_SIZE = 16
    private const val IV_SIZE = 12
    private const val TAG_BITS = 128
    private const val KEY_BITS = 256
    private const val HEADER_SIZE = 4 + 1 + 4 + SALT_SIZE + IV_SIZE

    fun encrypt(
        plain: ByteArray,
        passphrase: CharArray,
        iterations: Int = DEFAULT_ITERATIONS,
        random: SecureRandom = SecureRandom()
    ): ByteArray {
        require(iterations in 1..MAX_ITERATIONS) { "iterations out of range" }
        val salt = ByteArray(SALT_SIZE).also { random.nextBytes(it) }
        val iv = ByteArray(IV_SIZE).also { random.nextBytes(it) }
        val header = ByteBuffer.allocate(HEADER_SIZE)
            .put(MAGIC)
            .put(VERSION.toByte())
            .putInt(iterations)
            .put(salt)
            .put(iv)
            .array()

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(passphrase, salt, iterations), GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(header)
        return header + cipher.doFinal(plain)
    }

    /** Melempar [BackupException]: bukan berkas cadangan, versi baru, atau kata sandi salah/berkas rusak. */
    fun decrypt(file: ByteArray, passphrase: CharArray): ByteArray {
        if (file.size < HEADER_SIZE + TAG_BITS / 8 || !file.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) {
            throw BackupException(BackupException.Reason.NOT_A_BACKUP)
        }
        val buffer = ByteBuffer.wrap(file, 0, HEADER_SIZE)
        buffer.position(MAGIC.size)
        if (buffer.get().toInt() != VERSION) {
            throw BackupException(BackupException.Reason.UNSUPPORTED_VERSION)
        }
        val iterations = buffer.getInt()
        if (iterations !in 1..MAX_ITERATIONS) throw BackupException(BackupException.Reason.NOT_A_BACKUP)
        val salt = ByteArray(SALT_SIZE).also { buffer.get(it) }
        val iv = ByteArray(IV_SIZE).also { buffer.get(it) }

        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(passphrase, salt, iterations), GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(file.copyOfRange(0, HEADER_SIZE))
            return cipher.doFinal(file, HEADER_SIZE, file.size - HEADER_SIZE)
        } catch (e: GeneralSecurityException) {
            throw BackupException(BackupException.Reason.WRONG_PASSPHRASE_OR_CORRUPT)
        }
    }

    private fun deriveKey(passphrase: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        // NFC agar kata sandi yang sama selalu menghasilkan kunci yang sama di keyboard berbeda.
        val normalized = Normalizer.normalize(String(passphrase), Normalizer.Form.NFC).toCharArray()
        val spec = PBEKeySpec(normalized, salt, iterations, KEY_BITS)
        try {
            val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            return SecretKeySpec(keyBytes, "AES")
        } finally {
            spec.clearPassword()
            normalized.fill('\u0000')
        }
    }
}
