package com.manifesta.app.data.backup

enum class PassphraseCheck { OK, TOO_SHORT, MISMATCH }

object BackupPolicy {
    const val MIN_LENGTH = 8

    /** [confirmation] null = tidak perlu konfirmasi (saat memulihkan). */
    fun check(passphrase: String, confirmation: String?): PassphraseCheck = when {
        passphrase.length < MIN_LENGTH -> PassphraseCheck.TOO_SHORT
        confirmation != null && confirmation != passphrase -> PassphraseCheck.MISMATCH
        else -> PassphraseCheck.OK
    }

    fun fileName(isoDate: String): String = "manifesta-backup-$isoDate.mnfb"
}
