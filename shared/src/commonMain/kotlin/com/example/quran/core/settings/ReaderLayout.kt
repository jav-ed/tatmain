package com.example.quran.core.settings

import com.example.quran.core.language.words.SettingsChoicesText

/** How the Arabic text and its translation share the screen (feature R3). */
enum class ReaderLayout(private val displayNameWords: () -> String) {
    /** Only the Arabic text. */
    ArabicOnly({ SettingsChoicesText.arabic }),

    /** Only the translation. */
    TranslationOnly({ SettingsChoicesText.translation }),

    /** The Arabic text with its translation underneath, ayah by ayah. */
    Stacked({ SettingsChoicesText.stacked }),

    /** The Arabic text on the left and its translation on the right, ayah by ayah. */
    SideBySide({ SettingsChoicesText.sideBySide });

    val displayName: String get() = displayNameWords()

    /** Whether the Arabic text is shown in this layout. */
    val showsArabic: Boolean get() = this != TranslationOnly

    /** Whether the translations are shown in this layout. */
    val showsTranslation: Boolean get() = this != ArabicOnly
}
