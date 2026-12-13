package com.example.quran.core.design.typography

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.example.quran.resources.Res
import com.example.quran.resources.noto_nastaliq_urdu
import org.jetbrains.compose.resources.Font

/**
 * How a translation is set in type: its font family (null for the interface font) and how much larger and taller
 * its lines are than the size the reader chose. The system fonts shape some scripts badly, and Urdu is written in
 * Nastaliq, which stands taller and needs a larger size and more line height to be as readable as Latin text.
 */
class TranslationFace(val family: FontFamily?, val sizeScale: Float, val lineHeight: Float) {
    companion object {
        /** The interface font, for translations in Latin script. */
        val Default = TranslationFace(family = null, sizeScale = 1f, lineHeight = 1.45f)
    }
}

/**
 * The type for the translation with this id (such as ur.jalandhry), chosen by the language code before the dot.
 * Urdu has its own face. A translation in Latin script is set in [latinFont], the reader's choice, unless that face lacks letters of
 * its language ([LatinFont.lacksLettersOf]). Every other language uses the default, because the Latin faces have no letters for its script.
 * Loading a font resource needs a composition, hence @Composable.
 */
@Composable
fun translationFace(translationId: String?, latinFont: LatinFont = LatinFont.System): TranslationFace {
    val language = translationId?.substringBefore('.')
    return when {
        language == "ur" -> TranslationFace(family = FontFamily(Font(Res.font.noto_nastaliq_urdu)), sizeScale = 1.15f, lineHeight = 2.1f)
        latinFont.supportsLatinFont(translationId) -> TranslationFace(family = latinFont.family(), sizeScale = latinFont.translationScale, lineHeight = 1.45f)
        else -> TranslationFace.Default
    }
}

/** Whether this face actually sets the chosen translation in the reader. */
fun LatinFont.supportsLatinFont(translationId: String?): Boolean {
    val language = translationId?.substringBefore('.') ?: return false
    return language in LATIN_LANGUAGES && language !in lacksLettersOf
}

// The languages of the translation list that are written in Latin script (read from the names in the download catalog, 2026-10-11). Uzbek,
// Tatar, Kurdish and Bulgarian are not: their translations are in Cyrillic or Arabic script.
private val LATIN_LANGUAGES = setOf(
    "az", "ber", "bs", "cs", "de", "en", "es", "fr", "ha", "id", "it", "ms", "nl", "no", "pl", "pt", "ro", "so", "sq", "sv", "sw", "tr",
)
