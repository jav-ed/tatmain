package com.example.quran.core.design.theme

import androidx.compose.ui.graphics.Color

/**
 * The design themes the reader can choose between (feature R8). The names are saved in the settings file,
 * so a theme is never renamed without a migration. Adding a theme is adding a palette here.
 */
enum class AppTheme(val displayName: String, val palette: ThemePalette) {
    /** Warm ivory paper with deep green ink: the default. */
    Light("Light", ThemePalette(paper = Color(0xFFFBF7EE), raised = Color(0xFFFFFFFF), ink = Color(0xFF1F2420), accent = Color(0xFF0E5C4A), gold = Color(0xFFA9812B), isDark = false)),

    /** A deeper, warmer paper for long reading. */
    Sepia("Sepia", ThemePalette(paper = Color(0xFFF1E6CF), raised = Color(0xFFF8EFDC), ink = Color(0xFF2B2418), accent = Color(0xFF6B4A1E), gold = Color(0xFF9C7425), isDark = false)),

    /** Pale olive-cream paper and olive ink, quiet like a grove in the morning. */
    Olive("Olive", ThemePalette(paper = Color(0xFFEEF0DE), raised = Color(0xFFF8F9EC), ink = Color(0xFF222A17), accent = Color(0xFF4B6221), gold = Color(0xFF8F7A2B), isDark = false)),

    /** Light desert sand with terracotta. */
    Sand("Sand", ThemePalette(paper = Color(0xFFF6EFE3), raised = Color(0xFFFCF7EE), ink = Color(0xFF2E2A24), accent = Color(0xFFA24A28), gold = Color(0xFF8F6F22), isDark = false)),

    /** Dark green night with soft ivory text. */
    Dark("Dark", ThemePalette(paper = Color(0xFF0F1512), raised = Color(0xFF17211C), ink = Color(0xFFE9E5D8), accent = Color(0xFF4FB59A), gold = Color(0xFFD2AE5C), isDark = true)),

    /** Deep midnight blue with a soft blue accent. */
    Night("Night", ThemePalette(paper = Color(0xFF0B1220), raised = Color(0xFF131D31), ink = Color(0xFFE6E9F0), accent = Color(0xFF7FA8EE), gold = Color(0xFFD4B36A), isDark = true, highlightTint = Color(0xFF7FA8EE))),

    /** True black for OLED screens, with the same ink and gold as Dark. */
    Black("Black", ThemePalette(paper = Color(0xFF000000), raised = Color(0xFF0E110F), ink = Color(0xFFE9E5D8), accent = Color(0xFF4FB59A), gold = Color(0xFFD2AE5C), isDark = true)),

    /** Pure black on pure white with a deep blue accent and dark gold: the strongest contrast, for bright light and weak eyes. */
    Contrast("Contrast", ThemePalette(paper = Color(0xFFFFFFFF), raised = Color(0xFFF2F2F2), ink = Color(0xFF000000), accent = Color(0xFF0B3D91), gold = Color(0xFF6B4A00), isDark = false, steps = HIGH_CONTRAST_STEPS)),

    /** Pure white on pure black with a light blue accent and bright gold. */
    ContrastDark("Contrast dark", ThemePalette(paper = Color(0xFF000000), raised = Color(0xFF1A1A1A), ink = Color(0xFFFFFFFF), accent = Color(0xFF8AB4FF), gold = Color(0xFFFFD166), isDark = true, steps = HIGH_CONTRAST_STEPS));

    val colors: QuranColors = palette.toColors()
}
