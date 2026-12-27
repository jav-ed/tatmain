package com.example.quran.core.model.translation

import com.example.quran.core.language.languageName
import kotlinx.serialization.Serializable

/** A translation the reader can pick, with enough to show in a list without reading the whole file. */
@Serializable
data class TranslationChoice(
    val id: String,
    val language: String,
    val name: String,
    /** The version QuranEnc gives its text, which has to be shown. Null for a text of Tanzil, which has none. */
    val version: String? = null,
    /** How many explanations of the translators the current version has. 0 for a text of Tanzil and for the few of QuranEnc without any. */
    val explanations: Int = 0,
) {
    /** [language] as the reader calls it. The lists are grouped and remembered by [language]. */
    val languageName: String get() = languageName(language)

    /** Only the texts of QuranEnc come with a version, and most of them with the translators' explanations. */
    val fromQuranEnc: Boolean get() = version != null

    /** The language and the translator in one line, how a translation is named wherever it is listed. */
    val label: String get() = "$languageName · $name"
}
