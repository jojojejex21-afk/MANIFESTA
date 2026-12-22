package com.manifesta.app.data.backup

import com.manifesta.app.data.journal.FakeCipher
import com.manifesta.app.data.journal.FakeJournalDao
import com.manifesta.app.data.journal.JournalRepository
import com.manifesta.app.data.journal.JournalType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private const val FAST = 1_000 // iterasi rendah khusus tes agar cepat

private fun reasonOf(block: () -> Unit): BackupException.Reason? =
    try {
        block()
        null
    } catch (e: BackupException) {
        e.reason
    }

class BackupFormatTest {
    private val sample = BackupContent(
        exportedAt = 1_700_000_000_000L,
        entries = listOf(
            BackupEntry("MANIFESTATION", "Judul Ünïcödé 🌙", "Isi dengan emoji ✨ dan\nbaris baru", 10L, 20L),
            BackupEntry("GRATITUDE", "", "", 0L, 0L)
        )
    )

    @Test
    fun roundTripKeepsEverythingIncludingUnicode() {
        assertEquals(sample, BackupFormat.decode(BackupFormat.encode(sample)))
    }

    @Test
    fun emptyBackupRoundTrips() {
        val empty = BackupContent(5L, emptyList())
        assertEquals(empty, BackupFormat.decode(BackupFormat.encode(empty)))
    }

    @Test
    fun veryLongEntryRoundTrips() {
        val long = BackupContent(1L, listOf(BackupEntry("SCRIPTING", "t", "x".repeat(300_000), 1L, 2L)))
        assertEquals(long, BackupFormat.decode(BackupFormat.encode(long)))
    }

    @Test
    fun garbageAndTruncationAreRejected() {
        assertEquals(BackupException.Reason.NOT_A_BACKUP, reasonOf { BackupFormat.decode(ByteArray(0)) })
        val good = BackupFormat.encode(sample)
        assertEquals(BackupException.Reason.NOT_A_BACKUP, reasonOf { BackupFormat.decode(good.copyOf(good.size - 3)) })
        assertEquals(BackupException.Reason.NOT_A_BACKUP, reasonOf { BackupFormat.decode(good + byteArrayOf(1)) })
    }

    @Test
    fun otherFormatVersionIsReported() {
        val bytes = BackupFormat.encode(sample)
        bytes[3] = 9 // byte terakhir dari Int versi besar-endian
        assertEquals(BackupException.Reason.UNSUPPORTED_VERSION, reasonOf { BackupFormat.decode(bytes) })
    }

    @Test
    fun absurdLengthsDoNotAllocateOrCrash() {
        val bytes = BackupFormat.encode(BackupContent(1L, listOf(BackupEntry("A", "b", "c", 1L, 1L))))
        // Int panjang string pertama berada setelah versi(4) + waktu(8) + jumlah(4) = indeks 16.
        bytes[16] = 0x7F
        assertEquals(BackupException.Reason.NOT_A_BACKUP, reasonOf { BackupFormat.decode(bytes) })
    }
}

class BackupCryptoTest {
    private val plain = "rahasia jurnal ✨".toByteArray()
    private val pass = "kata sandi kuat".toCharArray()

    @Test
    fun encryptThenDecryptRestoresThePlaintext() {
        val file = BackupCrypto.encrypt(plain, pass, FAST)
        assertArrayEquals(plain, BackupCrypto.decrypt(file, pass))
    }

    @Test
    fun fileDoesNotContainThePlaintext() {
        val file = BackupCrypto.encrypt("TOP-SECRET-MARKER".toByteArray(), pass, FAST)
        assertFalse(String(file, Charsets.ISO_8859_1).contains("TOP-SECRET-MARKER"))
    }

    @Test
    fun sameInputGivesDifferentFilesBecauseSaltAndIvAreRandom() {
        assertFalse(BackupCrypto.encrypt(plain, pass, FAST).contentEquals(BackupCrypto.encrypt(plain, pass, FAST)))
    }

    @Test
    fun wrongPassphraseIsDetected() {
        val file = BackupCrypto.encrypt(plain, pass, FAST)
        assertEquals(
            BackupException.Reason.WRONG_PASSPHRASE_OR_CORRUPT,
            reasonOf { BackupCrypto.decrypt(file, "salah banget".toCharArray()) }
        )
    }

    @Test
    fun anyTamperingIsDetected() {
        val file = BackupCrypto.encrypt(plain, pass, FAST)
        for (index in listOf(10, 20, 30, file.size / 2, file.size - 1)) {
            val damaged = file.copyOf()
            damaged[index] = (damaged[index].toInt() xor 0x01).toByte()
            assertTrue("index $index", reasonOf { BackupCrypto.decrypt(damaged, pass) } != null)
        }
    }

    @Test
    fun notABackupAndTooShortAreRecognised() {
        assertEquals(BackupException.Reason.NOT_A_BACKUP, reasonOf { BackupCrypto.decrypt(ByteArray(5), pass) })
        val wrongMagic = BackupCrypto.encrypt(plain, pass, FAST).also { it[0] = 'X'.code.toByte() }
        assertEquals(BackupException.Reason.NOT_A_BACKUP, reasonOf { BackupCrypto.decrypt(wrongMagic, pass) })
    }

    @Test
    fun otherFileVersionIsReported() {
        val file = BackupCrypto.encrypt(plain, pass, FAST).also { it[4] = 2 }
        assertEquals(BackupException.Reason.UNSUPPORTED_VERSION, reasonOf { BackupCrypto.decrypt(file, pass) })
    }

    @Test
    fun equivalentUnicodeFormsOfThePassphraseWork() {
        val composed = "caf\u00e9-aman-123".toCharArray()
        val decomposed = "cafe\u0301-aman-123".toCharArray()
        val file = BackupCrypto.encrypt(plain, composed, FAST)
        assertArrayEquals(plain, BackupCrypto.decrypt(file, decomposed))
    }

    @Test
    fun invalidIterationCountIsRejectedOnEncrypt() {
        try {
            BackupCrypto.encrypt(plain, pass, 0)
            fail("seharusnya menolak")
        } catch (e: IllegalArgumentException) {
            // diharapkan
        }
    }
}

class BackupPolicyTest {
    @Test
    fun passphraseRules() {
        assertEquals(PassphraseCheck.TOO_SHORT, BackupPolicy.check("1234567", "1234567"))
        assertEquals(PassphraseCheck.MISMATCH, BackupPolicy.check("12345678", "87654321"))
        assertEquals(PassphraseCheck.OK, BackupPolicy.check("12345678", "12345678"))
        assertEquals(PassphraseCheck.OK, BackupPolicy.check("12345678", null))
    }

    @Test
    fun fileNameUsesTheDate() {
        assertEquals("manifesta-backup-2026-01-12.mnfb", BackupPolicy.fileName("2026-01-12"))
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BackupServiceTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val pass = "kata sandi cadangan".toCharArray()

    private class Side {
        val dao = FakeJournalDao()
    }

    private fun repo(side: Side, dispatcher: kotlinx.coroutines.CoroutineDispatcher) =
        JournalRepository(side.dao, FakeCipher(), dispatcher)

    private val source = Side()
    private val target = Side()
    private val sourceRepo get() = repo(source, dispatcher)
    private val targetRepo get() = repo(target, dispatcher)
    private val sourceService get() = BackupService(sourceRepo, { 99L }, FAST)
    private val targetService get() = BackupService(targetRepo, { 99L }, FAST)

    @Test
    fun backupAndRestoreIntoAnEmptyDeviceRecreatesAllEntries() = runTest {
        sourceRepo.add(JournalType.MANIFESTATION, "Tujuan", "Aku menjadi aku", now = 100L)
        sourceRepo.add(JournalType.SCRIPTING, "Hari ideal", "Pagi yang tenang", now = 200L)
        sourceRepo.add(JournalType.GRATITUDE, "Syukur", "Teh hangat 🍵", now = 300L)

        val file = sourceService.createBackup(pass)
        assertEquals(3, file.entryCount)

        val summary = targetService.restore(file.bytes, pass)
        assertEquals(RestoreSummary(imported = 3, alreadyPresent = 0), summary)

        val restored = targetRepo.exportAll().sortedBy { it.createdAt }
        assertEquals(listOf("Tujuan", "Hari ideal", "Syukur"), restored.map { it.title })
        assertEquals(listOf(JournalType.MANIFESTATION, JournalType.SCRIPTING, JournalType.GRATITUDE), restored.map { it.type })
        assertEquals("Teh hangat 🍵", restored.last().body)
        assertEquals(listOf(100L, 200L, 300L), restored.map { it.createdAt })
    }

    @Test
    fun restoringPreservesOriginalTimestamps() = runTest {
        val id = sourceRepo.add(JournalType.MANIFESTATION, "A", "B", now = 111L)
        sourceRepo.update(id, "A2", "B2", now = 222L)
        val file = sourceService.createBackup(pass)
        targetService.restore(file.bytes, pass)
        val entry = targetRepo.exportAll().single()
        assertEquals(111L, entry.createdAt)
        assertEquals(222L, entry.updatedAt)
    }

    @Test
    fun restoringTwiceDoesNotDuplicate() = runTest {
        sourceRepo.add(JournalType.MANIFESTATION, "A", "B", now = 1L)
        val file = sourceService.createBackup(pass)
        targetService.restore(file.bytes, pass)
        val second = targetService.restore(file.bytes, pass)
        assertEquals(RestoreSummary(imported = 0, alreadyPresent = 1), second)
        assertEquals(1, targetRepo.exportAll().size)
    }

    @Test
    fun restoreOnlyAddsMissingEntriesAndNeverTouchesExistingOnes() = runTest {
        sourceRepo.add(JournalType.MANIFESTATION, "Sama", "isi sama", now = 1L)
        sourceRepo.add(JournalType.GRATITUDE, "Baru", "dari cadangan", now = 2L)
        val file = sourceService.createBackup(pass)

        targetRepo.add(JournalType.MANIFESTATION, "Sama", "isi sama", now = 1L)
        targetRepo.add(JournalType.SCRIPTING, "Milik HP ini", "jangan hilang", now = 5L)

        val summary = targetService.restore(file.bytes, pass)
        assertEquals(RestoreSummary(imported = 1, alreadyPresent = 1), summary)
        assertEquals(
            setOf("Sama", "Baru", "Milik HP ini"),
            targetRepo.exportAll().map { it.title }.toSet()
        )
    }

    @Test
    fun wrongPassphraseLeavesTheDatabaseUntouched() = runTest {
        sourceRepo.add(JournalType.MANIFESTATION, "A", "B", now = 1L)
        val file = sourceService.createBackup(pass)
        targetRepo.add(JournalType.GRATITUDE, "Lama", "tetap ada", now = 9L)

        val reason = try {
            targetService.restore(file.bytes, "kata sandi salah".toCharArray())
            null
        } catch (e: BackupException) {
            e.reason
        }
        assertEquals(BackupException.Reason.WRONG_PASSPHRASE_OR_CORRUPT, reason)
        assertEquals(listOf("Lama"), targetRepo.exportAll().map { it.title })
    }

    @Test
    fun backupFileDoesNotContainEntryTextInPlain() = runTest {
        sourceRepo.add(JournalType.MANIFESTATION, "JUDUL-RAHASIA", "ISI-RAHASIA", now = 1L)
        val file = sourceService.createBackup(pass)
        val text = String(file.bytes, Charsets.ISO_8859_1)
        assertFalse(text.contains("JUDUL-RAHASIA"))
        assertFalse(text.contains("ISI-RAHASIA"))
        assertNotEquals(0, file.bytes.size)
    }

    @Test
    fun emptyJournalsStillProduceAValidBackup() = runTest {
        val file = sourceService.createBackup(pass)
        assertEquals(0, file.entryCount)
        assertEquals(RestoreSummary(0, 0), targetService.restore(file.bytes, pass))
    }

    @Test
    fun entriesOfUnknownTypesInABackupAreSkippedNotCrashing() = runTest {
        val payload = BackupFormat.encode(
            BackupContent(
                1L,
                listOf(
                    BackupEntry("TYPE_FROM_THE_FUTURE", "x", "y", 1L, 1L),
                    BackupEntry("GRATITUDE", "ok", "ok", 2L, 2L)
                )
            )
        )
        val file = BackupCrypto.encrypt(payload, pass, FAST)
        val summary = targetService.restore(file, pass)
        assertEquals(RestoreSummary(imported = 1, alreadyPresent = 0), summary)
    }
}
