package com.example.quran.core.model

/** What a Tanzil translation file says about itself in its footer. Shown in credits, unchanged. */
data class TranslationInfo(
    val id: String,
    val name: String,
    val translator: String,
    val language: String,
    val lastUpdate: String,
    val source: String,
)

/**
 * One published translation: who made it, and its text for every ayah. [passages] are the lines exactly as imported, with the file's own markup
 * inside them (the transliteration has underlined and bold letters, see [Markup]). [plain] is the same ayat with that markup taken out, which is
 * what copying and searching work on; it is the very same text as [passages] where the file has no markup.
 */
class Translation(val info: TranslationInfo, val passages: Passages) {
    val plain: Passages = if (hasMarkup()) passages.map { Markup.parse(it).plain } else passages

    // One look at every line, which is quick next to reading the file, and which settles that the markup is something this app can draw.
    private fun hasMarkup(): Boolean = (1..SURAH_COUNT).any { surah -> passages.surah(surah).any(Markup::hasMarkup) }
}
