package com.example.quran.core.design.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Every design theme keeps readable contrast, measured on the colors the screens really get (translucent
 * roles are first laid over the page they sit on). A new theme must pass here before it can be offered.
 * The limits are the WCAG ones: 7 for the reading text, 4.5 for other text and active controls, 3 for ornaments and for the edges that tell what a control is. The gold has
 * two jobs: as a line, a ring or a frame it is the ornament and 3 is enough; as the letters of a label or a caption it is small text and has to read at 4.5 like all other text.
 */
class ThemeContrastTest {
    private fun channel(value: Float): Double =
        if (value <= 0.03928f) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)

    private fun luminance(c: Color): Double = 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)

    private fun contrast(a: Color, b: Color): Double {
        val (high, low) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (high + 0.05) / (low + 0.05)
    }

    // The color as it appears when laid over the opaque color behind it.
    private fun over(color: Color, behind: Color): Color {
        val a = color.alpha
        return Color(
            red = color.red * a + behind.red * (1 - a),
            green = color.green * a + behind.green * (1 - a),
            blue = color.blue * a + behind.blue * (1 - a),
        )
    }

    private fun assertAtLeast(theme: AppTheme, what: String, actual: Double, limit: Double) =
        assertTrue(actual >= limit, "${theme.name}: $what has contrast $actual, needs $limit")

    @Test
    fun everyThemeIsReadable() {
        for (theme in AppTheme.entries) {
            val c = theme.colors
            assertAtLeast(theme, "text on the page", contrast(c.text, c.background), 7.0)
            assertAtLeast(theme, "text on a raised area", contrast(c.text, c.surface), 7.0)
            assertAtLeast(theme, "secondary text on the page", contrast(over(c.textSecondary, c.background), c.background), 4.5)
            assertAtLeast(theme, "secondary text on a raised area", contrast(over(c.textSecondary, c.surface), c.surface), 4.5)
            assertAtLeast(theme, "text on the accent", contrast(c.onAccent, c.accent), 4.5)
            assertAtLeast(theme, "words on the foot of a sheet", contrast(c.onFoot, c.foot), 4.5)
            assertAtLeast(theme, "accent on the page", contrast(c.accent, c.background), 4.5)
            assertAtLeast(theme, "accent on a raised area", contrast(c.accent, c.surface), 4.5)
            assertAtLeast(theme, "ornaments on the page", contrast(c.ornament, c.background), 3.0)
            assertAtLeast(theme, "text on the highlighted ayah", contrast(c.text, over(c.highlight, c.background)), 7.0)
            // The recited word is lit in the accent on the wash of the ayah that plays; the Arabic is large text, so 3 (WCAG 1.4.3).
            assertAtLeast(theme, "the lit word on the highlighted ayah", contrast(c.accent, over(c.highlight, c.background)), 3.0)
        }
    }

    @Test
    fun readingPanelKeepsBothNamesAndLabelsReadable() {
        for (theme in AppTheme.entries) {
            val c = theme.colors
            for (paper in listOf(c.tintedPaper, c.surface)) {
                assertAtLeast(theme, "surah names on reading paper", contrast(c.text, paper), 7.0)
                assertAtLeast(theme, "reading action on reading paper", contrast(c.ornamentText, paper), 4.5)
                assertAtLeast(theme, "saved position on reading paper", contrast(over(c.textSecondary, paper), paper), 4.5)
            }
        }
    }

    // The ornament gold is 3.35 on the paper of Light: enough for a line, not for the letters of a 14 sp label, which is why text takes its own gold. The highlighted ayah is the hardest
    // surface a gold caption can sit on (the line name under an ayah, the Hijri number of today in the calendar).
    @Test
    fun goldAsTextReadsOnThePageOnACardAndOnAHighlightedAyah() {
        for (theme in AppTheme.entries) {
            val c = theme.colors
            assertAtLeast(theme, "gold text on the page", contrast(c.ornamentText, c.background), 4.5)
            assertAtLeast(theme, "gold text on a raised area", contrast(c.ornamentText, c.surface), 4.5)
            assertAtLeast(theme, "gold text on the highlighted ayah", contrast(c.ornamentText, over(c.highlight, c.background)), 4.5)
        }
    }

    // The dark glass (the seek lens, the cloth of the Quran mark) runs from hero to heroDeep and what is drawn on it sits anywhere on the way. In every theme hero is the lighter end, so a light line has
    // the least contrast there; the deeper end is checked too.
    @Test
    fun theDarkGlassReadsAtBothEnds() {
        for (theme in AppTheme.entries) {
            val c = theme.colors
            for ((end, name) in listOf(c.hero to "lighter end", c.heroDeep to "deeper end")) {
                assertAtLeast(theme, "the number at the $name of the dark glass", contrast(c.onHero, end), 4.5)
                assertAtLeast(theme, "a quiet word at the $name of the dark glass", contrast(over(c.heroQuiet, end), end), 4.5)
                assertAtLeast(theme, "gold at the $name of the dark glass", contrast(c.heroOrnament, end), 4.5)
            }
        }
    }

    // A ring, a switch that is off and the outline of a field tell what a thing is and what state it is in (WCAG 1.4.11), so their edge reads at 3. A field is drawn on a raised area
    // inside the page, so its edge has to stand out from both.
    @Test
    fun theEdgeOfAControlReadsOnThePageAndOnACard() {
        for (theme in AppTheme.entries) {
            val c = theme.colors
            assertAtLeast(theme, "an edge on the page", contrast(over(c.edge, c.background), c.background), 3.0)
            assertAtLeast(theme, "an edge on a raised area", contrast(over(c.edge, c.surface), c.surface), 3.0)
            assertAtLeast(theme, "the edge of a field against the page around it", contrast(over(c.edge, c.surface), c.background), 3.0)
        }
    }

    @Test
    fun theHighContrastThemesAreStrongerEverywhere() {
        for (theme in listOf(AppTheme.Contrast, AppTheme.ContrastDark)) {
            val c = theme.colors
            assertAtLeast(theme, "secondary text on the page", contrast(over(c.textSecondary, c.background), c.background), 7.0)
            assertAtLeast(theme, "ornaments on the page", contrast(c.ornament, c.background), 4.5)
            assertAtLeast(theme, "an edge on the page", contrast(over(c.edge, c.background), c.background), 4.5)
            assertAtLeast(theme, "dividers on the page", contrast(over(c.divider, c.background), c.background), 3.0)
            assertAtLeast(theme, "text on the accent", contrast(c.onAccent, c.accent), 7.0)
        }
    }

    @Test
    fun darkFlagMatchesTheLuminanceOfThePage() {
        for (theme in AppTheme.entries) {
            val pageIsDark = luminance(theme.colors.background) < 0.18
            assertTrue(theme.colors.isDark == pageIsDark, "${theme.name}: isDark does not match its page color")
        }
    }
}
