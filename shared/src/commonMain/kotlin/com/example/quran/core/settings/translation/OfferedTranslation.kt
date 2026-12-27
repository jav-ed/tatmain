package com.example.quran.core.settings.translation

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.quran.core.language.words.InterfaceLanguage
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.isTransliteration
import com.example.quran.core.settings.primaryTranslation
import com.example.quran.core.settings.shownTranslationIds
import kotlinx.coroutines.flow.first

/** The language a translation is in ("de"), the first part of its id. */
internal val TranslationChoice.languageTag: String get() = id.substringBefore('.')

/** The first translation in [language] that is on the phone, or null. */
internal fun List<TranslationChoice>.firstIn(language: InterfaceLanguage): TranslationChoice? = firstOrNull { it.languageTag == language.tag && !it.id.isTransliteration() }

/**
 * The translation to offer a reader whose app follows the phone into [spoken] while they still read a translation in another language (owner, 2026-12-27: offer it once). Null where there is
 * nothing to offer: a language that was chosen by hand brought its question with it, and who reads the Arabic alone asked for no translation. [offered] holds the languages that had their turn.
 */
internal fun ReadingSettings.translationToOffer(spoken: InterfaceLanguage, choices: List<TranslationChoice>, offered: Set<String>): TranslationChoice? = when {
    interfaceLanguage != null || spoken == InterfaceLanguage.English || spoken.tag in offered -> null
    primaryTranslation == null || shownTranslationIds.any { it.substringBefore('.') == spoken.tag } -> null
    else -> choices.firstIn(spoken)
}

/** The languages a translation was offered in, by their tag. Each is offered once. */
class OfferedTranslations(private val store: DataStore<Preferences>) {
    suspend fun load(): Set<String> = store.data.first()[OFFERED] ?: emptySet()

    suspend fun add(tag: String) { store.edit { it[OFFERED] = (it[OFFERED] ?: emptySet()) + tag } }

    private companion object { val OFFERED = stringSetPreferencesKey("offered_translations_v1") }
}
