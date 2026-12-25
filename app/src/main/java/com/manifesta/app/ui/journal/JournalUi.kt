package com.manifesta.app.ui.journal

import androidx.annotation.StringRes
import com.manifesta.app.R
import com.manifesta.app.data.journal.JournalType

@StringRes
fun JournalType.titleRes(): Int = when (this) {
    JournalType.MANIFESTATION -> R.string.feat_journal
    JournalType.SCRIPTING -> R.string.feat_scripting
    JournalType.GRATITUDE -> R.string.feat_gratitude
}

/** Teks panduan di kolom isi editor, berbeda per jenis catatan. */
@StringRes
fun JournalType.bodyHintRes(): Int = when (this) {
    JournalType.MANIFESTATION -> R.string.editor_hint_body
    JournalType.SCRIPTING -> R.string.editor_hint_body_scripting
    JournalType.GRATITUDE -> R.string.editor_hint_body_gratitude
}

@StringRes
fun JournalType.emptyHintRes(): Int = when (this) {
    JournalType.MANIFESTATION -> R.string.journal_empty_hint
    JournalType.SCRIPTING -> R.string.journal_empty_hint_scripting
    JournalType.GRATITUDE -> R.string.journal_empty_hint_gratitude
}

/** Id fitur di tab Manifest yang membuka jurnal; null jika fitur itu bukan jurnal. */
fun journalTypeForFeature(featureId: String): JournalType? = when (featureId) {
    "journal" -> JournalType.MANIFESTATION
    "scripting" -> JournalType.SCRIPTING
    "gratitude" -> JournalType.GRATITUDE
    else -> null
}
