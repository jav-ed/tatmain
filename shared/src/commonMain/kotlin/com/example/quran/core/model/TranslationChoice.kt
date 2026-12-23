package com.example.quran.core.model

import kotlinx.serialization.Serializable

/** A translation the reader can pick, with enough to show in a list without reading the whole file. */
@Serializable
data class TranslationChoice(
    val id: String,
    val language: String,
    val name: String,
    /** The version QuranEnc gives its text, which has to be shown. Null for a text of Tanzil, which has none. */
    val version: String? = null,
) {
    /** Only the texts of QuranEnc come with a version, and with the translators' explanations. */
    val fromQuranEnc: Boolean get() = version != null

    /** The language and the translator in one line, how a translation is named wherever it is listed. */
    val label: String get() = "$language · $name"
}
