package com.example.quran.core.model.translation

import com.example.quran.core.model.SURAH_COUNT
import com.example.quran.core.model.text.Markup
import com.example.quran.core.model.text.Passages
import com.example.quran.core.translations.mistakes.TranslationMistakes

/** What a translation file says about itself (Tanzil in its footer, QuranEnc in its head). Shown in credits, unchanged. */
data class TranslationInfo(
    val id: String,
    val name: String,
    val translator: String,
    val language: String,
    val lastUpdate: String,
    val source: String,
    /** The version QuranEnc gives its text, null for Tanzil's, which have none. */
    val version: String? = null,
) {
    /** Which version this is, as our list of translations names it. */
    val edition: String get() = version ?: lastUpdate

    /** How a copied or shared ayah names this translation: who made it and where it was published, as each source asks. */
    val credit: String get() = if (version == null) "$name, tanzil.net/trans" else "$name, QuranEnc.com, version $version"
}

/**
 * One published translation: who made it, and its text for every ayah. [passages] are the lines exactly as imported, with the file's own markup
 * inside them (the transliteration has underlined and bold letters, see [Markup]). [plain] is the same ayat with that markup taken out, which is
 * what copying and searching work on; it is the very same text as [passages] where the file has no markup.
 *
 * Some translators explain their own words ([explanations], null when the source publishes none). Their numbers stand in [passages]; [lines] are the ayat without them, for a place that has no
 * room for explanations, such as a picture to share.
 */
class Translation(
    val info: TranslationInfo,
    val passages: Passages,
    val explanations: Explanations? = null,
    /** The mistakes we know of in this version. The text holds them as they were published, and whoever shows an ayah says so. */
    val mistakes: TranslationMistakes = TranslationMistakes.None,
) {
    val lines: Passages = if (explanations == null) passages else passages.map { Explanations.read(it).text }
    val plain: Passages = if (hasMarkup()) lines.map { Markup.parse(it).plain } else lines

    fun withMistakes(known: TranslationMistakes) = Translation(info, passages, explanations, known)

    // One look at every line, which is quick next to reading the file, and which settles that the markup is something this app can draw.
    private fun hasMarkup(): Boolean = (1..SURAH_COUNT).any { surah -> passages.surah(surah).any(Markup::hasMarkup) }
}
