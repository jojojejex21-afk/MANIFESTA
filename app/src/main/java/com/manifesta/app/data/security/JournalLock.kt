package com.manifesta.app.data.security

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Apakah pengguna menyalakan kunci jurnal. Tidak sensitif, jadi cukup SharedPreferences. */
interface JournalLockSettings {
    fun isEnabled(): Boolean
    fun setEnabled(enabled: Boolean)
}

class SharedPrefsJournalLockSettings(context: Context) : JournalLockSettings {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun isEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, false)

    override fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    private companion object {
        const val PREFS = "manifesta_security"
        const val KEY_ENABLED = "journal_lock_enabled"
    }
}

/**
 * Status buka-kunci selama sesi: terbuka setelah verifikasi, dan terkunci lagi jika aplikasi berada
 * di latar belakang lebih lama dari [graceMillis].
 */
class JournalLockState(
    private val graceMillis: Long = DEFAULT_GRACE_MS,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    var unlocked by mutableStateOf(false)
        private set

    private var backgroundedAt = 0L

    fun onUnlocked() {
        unlocked = true
        backgroundedAt = 0L
    }

    fun lock() {
        unlocked = false
        backgroundedAt = 0L
    }

    fun onBackgrounded() {
        if (unlocked) backgroundedAt = clock()
    }

    fun onForegrounded() {
        if (unlocked && backgroundedAt != 0L && clock() - backgroundedAt > graceMillis) {
            unlocked = false
        }
        backgroundedAt = 0L
    }

    companion object {
        const val DEFAULT_GRACE_MS = 30_000L
    }
}

object JournalLockPolicy {
    /**
     * Jurnal ditutup hanya jika kunci menyala, perangkat punya cara verifikasi, dan belum dibuka.
     * Jika kunci layar dihapus dari perangkat, jurnal tidak dikunci agar isinya tidak terkunci selamanya.
     */
    fun isLocked(enabled: Boolean, deviceCanAuthenticate: Boolean, unlocked: Boolean): Boolean =
        enabled && deviceCanAuthenticate && !unlocked
}
