package com.example.quran.core.design.typography

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.quran.core.language.words.DownloadsFontsText
import com.example.quran.resources.Res
import com.example.quran.core.fonts.LocalDownloadedFonts
import com.example.quran.resources.figtree
import com.example.quran.resources.newsreader
import org.jetbrains.compose.resources.FontResource
import org.jetbrains.compose.resources.Font

/**
 * The faces for Latin text that the reader can choose between (feature R19), once for the interface and once for the translations.
 * [System] is the phone's own font. All the others are SIL Open Font License faces kept exactly as published,
 * licenses and the reasons for each: Quran_Resources: Project_Manag/Docs/Internal/Categories/Fonts/latin_Faces.md
 */
enum class LatinFont(private val displayNameWords: () -> String) {
    System({ DownloadsFontsText.systemFont }),

    /** A friendly geometric sans, the smallest of the faces. */
    Figtree({ "Figtree" }),

    /** A sans made by the Braille Institute so that no two letters can be mistaken for each other. */
    AtkinsonHyperlegible({ "Atkinson Hyperlegible" }),

    /** A serif made for reading on screens. */
    Newsreader({ "Newsreader" }),

    /** A warm contemporary serif. */
    Lora({ "Lora" }),

    /** A serif made for long reading, the most comfortable for pages of text and the heaviest. */
    Literata({ "Literata" });

    val displayName: String get() = displayNameWords()

    /**
     * How much larger than the chosen size a translation is set in this face, so that the same size reads equally big in every face. Matched by
     * the height of the small letters (the x-height in the face's OS/2 table, read on 2026-10-11): Figtree, Lora and Literata have 0.50 and
     * Atkinson Hyperlegible 0.496 of the font size, Newsreader only 0.426, so it is set 15 percent larger (0.426 x 1.15 is 0.49).
     */
    val translationScale: Float
        get() = if (this == Newsreader) 1.15f else 1f

    /** The name in a line of words, where "System font" would be heavy. */
    val shortName: String get() = if (this == System) DownloadsFontsText.system else displayName

    /**
     * The Latin-script languages (the code before the dot of a translation id) whose letters this face does not all have, so a translation in
     * one keeps the system font instead of showing a letter from another face in the middle of a word. Found on 2026-10-11 by checking the
     * face's character table for the letters of each language of the translation list (Quran_Resources: Project_Manag/Docs/Internal/Categories/Fonts/latin_Faces.md).
     */
    val lacksLettersOf: Set<String>
        get() = when (this) {
            System -> emptySet()
            Figtree -> setOf("az", "ha", "ber")
            AtkinsonHyperlegible -> setOf("az", "ha", "ber", "tr")
            Newsreader, Lora, Literata -> setOf("ha", "ber")
        }
}

/** The Compose font family for a choice, or null for the system font. Loading a font resource needs a composition, hence @Composable. */
@Composable
fun LatinFont.family(): FontFamily? = when (this) {
    LatinFont.System -> null
    LatinFont.Figtree -> variableFamily(Res.font.figtree)
    LatinFont.Newsreader -> variableFamily(Res.font.newsreader)
    LatinFont.AtkinsonHyperlegible, LatinFont.Lora, LatinFont.Literata ->
        LocalDownloadedFonts.current.families[this] ?: error("Cannot draw ${displayName}: its verified optional font is unavailable. Resolve the font recovery page before drawing reading content.")
}

// The weights the interface asks for (normal text, labels, titles, bold). A variable font holds all of them in one file, so the one file is
// loaded once per weight, and the library sets the weight on the font's axis from the weight given.
private val WEIGHTS = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

@Composable
private fun variableFamily(resource: FontResource): FontFamily =
    FontFamily(WEIGHTS.map { weight -> Font(resource, weight) })
