package com.example.quran.core.design.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp

/**
 * The few colors a design theme is made of. A new theme is these five colors and a flag, plus tints and opacity steps where it differs:
 * secondary text, dividers, the highlight and the dim layer are derived from them with the opacity steps
 * below. That keeps every theme consistent, and a translucent color also works over a background picture
 * or an animated scene (feature R17), where a fixed hex color would not.
 */
class ThemePalette(
    /** The page. */
    val paper: Color,
    /** Raised areas such as sheets and cards. */
    val raised: Color,
    /** The reading text. */
    val ink: Color,
    /** The color of active controls. The text on it is the paper color. */
    val accent: Color,
    /** The ornament color, also the tint of dividers and highlights. */
    val gold: Color,
    val isDark: Boolean,
    /**
     * The tint of the highlight behind the ayah the reader opened at. It is the ornament color unless a theme says
     * otherwise: gold over a blue page turns grey-brown, so Night tints its highlight with its own blue accent.
     */
    val highlightTint: Color = gold,
    /** The tint of dividers: the ornament color, or the ink in a look that is ink on paper. */
    val lineTint: Color = gold,
    /** The ground of a sheet's one action at its foot, and the words on it: the accent button of a classic palette, softened ink in a look that is ink on paper. */
    val foot: Color = accent,
    val onFoot: Color = paper,
    /** The opacity steps of this theme, or null for the set that suits its light or dark kind. High contrast themes set stronger ones. */
    val steps: OpacitySteps? = null,
)

/**
 * The opacity of each derived role, one step per role, defined once here. Dark themes need a stronger step
 * for the gold tints to show on a dark page and a lighter one for secondary text to stay calm.
 */
class OpacitySteps(
    val secondaryText: Float,
    val divider: Float,
    val highlight: Float,
    val scrim: Float,
    val veil: Float,
    /** The ink of the edge of a ring, a switch or a field: at least 3:1 on the page and on a card in every theme (ThemeContrastTest). */
    val edge: Float,
)

private val LIGHT_STEPS = OpacitySteps(secondaryText = 0.68f, divider = 0.22f, highlight = 0.14f, scrim = 0.35f, veil = 0.80f, edge = 0.55f)
private val DARK_STEPS = OpacitySteps(secondaryText = 0.62f, divider = 0.20f, highlight = 0.18f, scrim = 0.55f, veil = 0.82f, edge = 0.50f)

/** The high contrast themes: secondary text, dividers and edges stay strong, the highlight is clearer, the veil nearly solid. */
val HIGH_CONTRAST_STEPS = OpacitySteps(secondaryText = 0.80f, divider = 0.70f, highlight = 0.18f, scrim = 0.70f, veil = 0.92f, edge = 0.60f)

/** The roles of a theme: the base colors as they are, the rest as the base colors at a fixed opacity. */
fun ThemePalette.toColors(): QuranColors {
    val steps = steps ?: if (isDark) DARK_STEPS else LIGHT_STEPS
    val highlighted = highlightTint.copy(alpha = steps.highlight).compositeOver(paper)
    // The dark glass is the accent itself on a light page (no lift to a lighter start: the paper text on a lifted terracotta of Sand was 4.56:1 at the title and 3.4:1 as a quiet line).
    // On a dark page the accent is a light color made for text, so the card is the accent sunk into the page.
    val hero = if (isDark) lerp(accent, paper, HERO_SINK_TOP) else accent
    val onHero = if (isDark) ink else paper
    // The gold of a light theme is dark enough to be read on paper, so on the glass it is brightened; a dark theme's gold is bright already. Then it is brightened as far as the lighter
    // end of the card needs, because the small gold text of the card (its labels) sits on it too: on the terracotta card of Sand that is nearly cream.
    val heroGold = if (isDark) gold else lerp(gold, HERO_GOLD_LIGHT, HERO_GOLD_SHARE)
    // The lens is dark in every theme: the ink sunk toward black on a light page, the page lifted toward its ink on a dark one. Its text is the light one of the two base colors.
    val lens = if (isDark) lerp(paper, ink, LENS_LIFT) else lerp(ink, Color.Black, LENS_SINK)
    val onLens = if (isDark) ink else paper
    // Derive contrast-sensitive roles here. Screens and the catalogue should never rebuild this palette.
    return QuranColors(
        background = paper,
        surface = raised,
        text = ink,
        textSecondary = ink.copy(alpha = steps.secondaryText),
        // Use the same tested contrast step as a control outline, including the stronger high contrast step.
        disabled = ink.copy(alpha = steps.edge),
        accent = accent,
        foot = foot,
        onFoot = onFoot,
        onAccent = paper,
        ornament = gold,
        // The gold as letters is darkened toward the ink only as far as its theme needs (Light 3.35:1 on its paper is 5.4:1 as text), and only where it is text; lines and rings keep the gold.
        ornamentText = readable(gold, toward = ink, on = listOf(paper, raised, highlighted)),
        edge = ink.copy(alpha = steps.edge),
        divider = lineTint.copy(alpha = steps.divider),
        highlight = highlightTint.copy(alpha = steps.highlight),
        veil = paper.copy(alpha = steps.veil),
        scrim = Color.Black.copy(alpha = steps.scrim),
        isDark = isDark,
        hero = hero,
        heroDeep = if (isDark) lerp(accent, paper, HERO_SINK_BOTTOM) else lerp(accent, Color.Black, HERO_SHADE),
        onHero = onHero,
        heroOrnament = readable(heroGold, toward = HERO_GOLD_LIGHT, on = listOf(hero)),
        heroQuiet = onHero.copy(alpha = quietOpacity(onHero, hero, HERO_QUIET_FLOOR)),
        lens = lens,
        onLens = onLens,
        lensQuiet = onLens.copy(alpha = quietOpacity(onLens, lens, LENS_QUIET_FLOOR)),
        lensGold = readable(heroGold, toward = HERO_GOLD_LIGHT, on = listOf(lens)),
    )
}

private const val HERO_SHADE = 0.20f
private const val HERO_SINK_TOP = 0.65f
private const val HERO_SINK_BOTTOM = 0.82f
private val HERO_GOLD_LIGHT = Color(0xFFFFF1C2)
private const val HERO_GOLD_SHARE = 0.55f

// The lens: how far a dark page is lifted toward its ink, how far a light theme's ink is sunk toward black, and the least opacity of its small words (they are quieter than the number).
private const val LENS_LIFT = 0.07f
private const val LENS_SINK = 0.35f
private const val LENS_QUIET_FLOOR = 0.6f

// The quiet words on the glass are the paper (or the ink) at this opacity at least, and more where it is too light for them to read.
private const val HERO_QUIET_FLOOR = 0.78f
