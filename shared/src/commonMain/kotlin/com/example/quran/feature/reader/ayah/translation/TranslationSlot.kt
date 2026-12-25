package com.example.quran.feature.reader.ayah.translation

import com.example.quran.core.translations.mistakes.MistakeHere

/**
 * What goes in the translation place of an ayah. A translation is either there, still loading, or not
 * wanted. The two status cases are our own words, never text that looks like a translation.
 */
sealed interface TranslationSlot {
    /** The translation of this ayah, exactly as published, with what its translators explain about it ([explanations], empty for most ayat; their numbers stand in [text]), and the [mistake] we know of at this ayah, which is said above it. */
    data class Text(val text: String, val explanations: List<String> = emptyList(), val mistake: MistakeHere? = null) : TranslationSlot

    /** The chosen translation is still being read. */
    data object Loading : TranslationSlot

    /** The reader chose no translation. */
    data object NoneChosen : TranslationSlot
}
