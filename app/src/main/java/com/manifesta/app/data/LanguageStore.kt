package com.manifesta.app.data

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    INDONESIAN("in"),
    ENGLISH("en");

    companion object {
        fun fromStored(value: String?): AppLanguage =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

/** Menyimpan pilihan bahasa pengguna dan menerapkannya ke Context. Offline, tanpa library tambahan. */
object LanguageStore {
    private const val PREFS = "manifesta_settings"
    private const val KEY_LANGUAGE = "language"

    fun get(context: Context): AppLanguage {
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, null)
        return AppLanguage.fromStored(stored)
    }

    fun set(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language.name)
            .apply()
    }

    /** Dipanggil dari Activity.attachBaseContext agar seluruh UI memakai bahasa pilihan. */
    fun wrap(base: Context): Context {
        val tag = get(base).tag ?: return base
        val locale = Locale(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
