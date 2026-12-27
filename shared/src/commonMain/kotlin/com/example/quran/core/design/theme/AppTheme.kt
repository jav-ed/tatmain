package com.example.quran.core.design.theme

import androidx.compose.ui.graphics.Color
import com.example.quran.core.design.theme.themes.Look
import com.example.quran.core.design.theme.themes.ink.InkPalettes
import com.example.quran.core.language.words.LookStylesText

/**
 * The design themes the reader can choose between (feature R8). The names are saved in the settings file,
 * so a theme is never renamed without a migration. Adding a theme is adding a palette here.
 */
enum class AppTheme(private val displayNameWords: () -> String, val look: Look, val palette: ThemePalette) {
    /** Ink on paper: the default (owner, 2026-12-11), see [InkPalettes]. */
    Ink({ LookStylesText.ink }, Look.Ink, InkPalettes.light),

    /** The night face of Ink. */
    InkNight({ LookStylesText.inkNight }, Look.Ink, InkPalettes.night),

    /** Warm ivory paper with deep green ink: the default before Ink. */
    Light({ LookStylesText.light }, Look.Classic, ThemePalette(paper = Color(0xFFFBF7EE), raised = Color(0xFFFFFFFF), ink = Color(0xFF1F2420), accent = Color(0xFF0E5C4A), gold = Color(0xFFA9812B), isDark = false)),

    /** A deeper, warmer paper for long reading. */
    Sepia({ LookStylesText.sepia }, Look.Classic, ThemePalette(paper = Color(0xFFF1E6CF), raised = Color(0xFFF8EFDC), ink = Color(0xFF2B2418), accent = Color(0xFF6B4A1E), gold = Color(0xFF9C7425), isDark = false)),

    /** Pale olive-cream paper and olive ink, quiet like a grove in the morning. */
    Olive({ LookStylesText.olive }, Look.Classic, ThemePalette(paper = Color(0xFFEEF0DE), raised = Color(0xFFF8F9EC), ink = Color(0xFF222A17), accent = Color(0xFF4B6221), gold = Color(0xFF8F7A2B), isDark = false)),

    /** Light desert sand with terracotta. */
    Sand({ LookStylesText.sand }, Look.Classic, ThemePalette(paper = Color(0xFFF6EFE3), raised = Color(0xFFFCF7EE), ink = Color(0xFF2E2A24), accent = Color(0xFFA24A28), gold = Color(0xFF8F6F22), isDark = false)),

    /** Dark green night with soft ivory text. */
    Dark({ LookStylesText.dark }, Look.Classic, darkPalette(paper = Color(0xFF0F1512), raised = Color(0xFF17211C))),

    /** Deep midnight blue with a soft blue accent. */
    Night({ LookStylesText.night }, Look.Classic, ThemePalette(paper = Color(0xFF0B1220), raised = Color(0xFF131D31), ink = Color(0xFFE6E9F0), accent = nightBlue, gold = Color(0xFFD4B36A), isDark = true, highlightTint = nightBlue)),

    /** True black for OLED screens, with the same ink and gold as Dark. */
    Black({ LookStylesText.black }, Look.Classic, darkPalette(paper = Color(0xFF000000), raised = Color(0xFF0E110F))),

    /** Pure black on pure white with a deep blue accent and dark gold: the strongest contrast, for bright light and weak eyes. */
    Contrast({ LookStylesText.contrast }, Look.Classic, ThemePalette(paper = Color(0xFFFFFFFF), raised = Color(0xFFF2F2F2), ink = Color(0xFF000000), accent = Color(0xFF0B3D91), gold = Color(0xFF6B4A00), isDark = false, steps = HIGH_CONTRAST_STEPS)),

    /** Pure white on pure black with a light blue accent and bright gold. */
    ContrastDark({ LookStylesText.contrastDark }, Look.Classic, ThemePalette(paper = Color(0xFF000000), raised = Color(0xFF1A1A1A), ink = Color(0xFFFFFFFF), accent = Color(0xFF8AB4FF), gold = Color(0xFFFFD166), isDark = true, steps = HIGH_CONTRAST_STEPS));

    val displayName: String get() = displayNameWords()

    val colors: QuranColors = palette.toColors()
}

// Black changes the paper and raised surface only. Retuning Dark should keep their foregrounds together.
private fun darkPalette(paper: Color, raised: Color) = ThemePalette(
    paper = paper, raised = raised, ink = Color(0xFFE9E5D8), accent = Color(0xFF4FB59A), gold = Color(0xFFD2AE5C), isDark = true,
)

private val nightBlue = Color(0xFF7FA8EE)
