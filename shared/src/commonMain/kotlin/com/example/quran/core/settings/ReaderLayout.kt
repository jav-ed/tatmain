package com.example.quran.core.settings

/** How the Arabic text and its translation share the screen (feature R3). */
enum class ReaderLayout(val displayName: String) {
    /** Only the Arabic text. */
    ArabicOnly("Arabic"),

    /** Only the translation. */
    TranslationOnly("Translation"),

    /** The Arabic text with its translation underneath, ayah by ayah. */
    Stacked("Stacked"),

    /** The Arabic text on the left and its translation on the right, ayah by ayah. */
    SideBySide("Side by side");

    /** Whether the Arabic text is shown in this layout. */
    val showsArabic: Boolean get() = this != TranslationOnly

    /** Whether the translations are shown in this layout. */
    val showsTranslation: Boolean get() = this != ArabicOnly
}
