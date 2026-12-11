package com.example.quran.feature.reader.ayah

/**
 * What goes in the translation place of an ayah. A translation is either there, still loading, or not
 * wanted. The two status cases are our own words, never text that looks like a translation.
 */
sealed interface TranslationSlot {
    /** The translation of this ayah, exactly as published. */
    data class Text(val text: String) : TranslationSlot

    /** The chosen translation is still being read. */
    data object Loading : TranslationSlot

    /** The reader chose no translation. */
    data object NoneChosen : TranslationSlot
}
