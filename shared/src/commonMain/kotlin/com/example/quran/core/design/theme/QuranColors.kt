package com.example.quran.core.design.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp

/**
 * Every color the app uses, by role. Screens ask for a role (text, accent, divider), never for a hex value,
 * so a theme can change the whole look in one place. A role says what it is for, not what it looks like.
 * The roles are made from the few base colors of a theme, see ThemePalette.
 */
data class QuranColors(
    /** The page behind everything. */
    val background: Color,
    /** Raised areas: cards, sheets, the surah header. */
    val surface: Color,
    /** Main reading text, Arabic and translation titles. */
    val text: Color,
    /** Secondary text: translations, captions, meta lines. Translucent, so it fits on any background. */
    val textSecondary: Color,
    /** Labels and glyphs of unavailable controls on the page and on sheets. */
    val disabled: Color,
    /** Primary accent: buttons, active controls, the surah header fill. */
    val accent: Color,
    /** Text or icons placed on the accent color. */
    val onAccent: Color,
    /** The ground of a sheet's one action, at its foot, and the words on it (SheetFoot). */
    val foot: Color,
    val onFoot: Color,
    /** The gold of ornaments: frames, ayah markers, thin rules, rings, icons. It reads at 3:1 on the page, enough for a line and not for letters: for those use [ornamentText]. */
    val ornament: Color,
    /**
     * The gold as letters (section labels, captions, figures): the ornament gold made as dark as it needs to read at 4.5:1 on the page, on a card and on a highlighted ayah, and the
     * same gold where it reads already (every dark theme and the high contrast ones). Large text (the Bismillah at 34 sp) needs only 3:1 and keeps [ornament].
     */
    val ornamentText: Color,
    /** The edge of something that is chosen or written in: the ring of a row that is not chosen, a switch that is off, a field. Ink at an opacity that reads at 3:1 on the page and on a card. */
    val edge: Color,
    /** Hairlines between rows and around cards. Translucent. */
    val divider: Color,
    /** Soft wash behind the ayah that is selected or being recited. Translucent. */
    val highlight: Color,
    /** The page color at partial opacity: the calm layer text sits on when a background shows through. */
    val veil: Color,
    /** The dim layer behind a sheet or dialog. Translucent. */
    val scrim: Color,
    /** True for dark themes, so the system bars can pick light icons. */
    val isDark: Boolean,
    /** The dark glass of the lens of a seek bar and the cloth of the Quran mark: its fill at the top, which runs into [heroDeep] at the bottom. */
    val hero: Color,
    val heroDeep: Color,
    /** Text on that dark glass. */
    val onHero: Color,
    /** The bright gold of the lines and the small text on that glass and of the Quran mark, brightened as far as the lighter end needs to read at 4.5:1. */
    val heroOrnament: Color,
    /** The quiet words on that glass: [onHero] at the opacity that reads at 4.5:1 on the lighter end of it. Translucent. */
    val heroQuiet: Color,
    /**
     * The dark glass of what floats under a finger for a moment (the lens of the reader's edge slider, owner 2026-12-05: "a dark modern version"): near black on a light page, a step lighter than
     * the page on a dark one, so it reads as lifted in every theme. [onLens] is its text, [lensQuiet] its small words (4.5:1 at least), [lensGold] the one gold mark on it.
     */
    val lens: Color,
    val onLens: Color,
    val lensQuiet: Color,
    val lensGold: Color,
) {
    /** Strongest end of a tinted paper gradient. Light papers need less ink under small gold labels. */
    val tintedPaper = lerp(surface, accent, if (isDark) .115f else .065f)

    /** Quiet labels over the highlight need extra contrast on some palettes, including Sand. */
    val onHighlightSecondary = text.copy(alpha = maxOf(
        quietOpacity(text, highlight.compositeOver(background), textSecondary.alpha),
        quietOpacity(text, highlight.compositeOver(surface), textSecondary.alpha),
    ))
}
