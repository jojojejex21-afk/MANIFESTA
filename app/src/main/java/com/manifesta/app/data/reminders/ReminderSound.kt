package com.manifesta.app.data.reminders

/**
 * soundUri pada Reminder: null = suara bawaan sistem, "" = senyap, selain itu = URI nada pilihan.
 */
object ReminderSound {
    const val SILENT = ""

    /** Hasil pemilih nada: [picked] null = pengguna memilih Senyap; sama dengan [defaultUri] = bawaan. */
    fun fromPicked(picked: String?, defaultUri: String?): String? = when {
        picked == null -> SILENT
        picked == defaultUri -> null
        else -> picked
    }

    /** URI yang ditandai terpilih saat pemilih nada dibuka; null = tidak ada (senyap). */
    fun existingForPicker(soundUri: String?, defaultUri: String?): String? = when (soundUri) {
        null -> defaultUri
        SILENT -> null
        else -> soundUri
    }
}

/**
 * Saluran notifikasi Android tidak bisa diubah setelah dibuat, jadi setiap kombinasi
 * jenis + getar + suara memakai saluran sendiri dengan id yang stabil.
 */
object ReminderChannels {
    fun id(kind: ReminderKind, vibrate: Boolean, soundUri: String?): String {
        val sound = when (soundUri) {
            null -> "default"
            ReminderSound.SILENT -> "silent"
            else -> "%08x".format(soundUri.hashCode())
        }
        return "${kind.name.lowercase()}_${if (vibrate) "vib" else "novib"}_$sound"
    }
}
