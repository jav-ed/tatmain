package com.example.quran.core.design.backdrop.scene

import com.example.quran.core.design.backdrop.grove.GroveColors
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.example.quran.core.design.scene.shownSky
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.theme.QuranColors
import com.example.quran.core.design.theme.READABLE_CONTRAST
import com.example.quran.core.design.theme.contrastRatio
import com.example.quran.core.design.theme.readable
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.web.WebPlace

/**
 * These colors for a page over [page]. The veil is the lightest one under which the quiet words (the translation) still read on the brightest and on the darkest place of the scene
 * ([veiled]). A high contrast theme keeps its nearly solid veil.
 */
internal fun QuranColors.over(page: PageScene): QuranColors {
    val picture = page.scene.picture
    val tone = shownSky(page.scene, page.sky.moment).tone
    // Below this the scene pulls the eye from the words even where they read. Light paper over a night turns grey before its words stop reading, so there it stays paper with a breath of the scene
    // (seen on the S24+ with Sepia over Andalusia, 2026-12-22).
    val from = if (isDark) .60f else if (picture.place != null) PAPER_OVER_NIGHT else PAPER_OVER_NIGHT + (PAPER_OVER_DAY - PAPER_OVER_NIGHT) * tone.lit
    return veiled(listOf(picture.brightest(tone), Color.Black), from)
}

/** These colors for a page over the olive grove, which is drawn on this theme's own paper. */
internal fun QuranColors.overGrove(): QuranColors = veiled(GroveColors(this).extremes, from = .56f)

/**
 * These colors with the lightest veil from [from] on that lets the quiet words read wherever they stand on what lies [behind], also under the highlight of the recited ayah, because a scrolling line can
 * stand anywhere. The quiet words take a stronger ink than on paper, the recited ayah gets a calmer ground of its own, and the gold of small words is brought to the same measure.
 */
private fun QuranColors.veiled(behind: List<Color>, from: Float): QuranColors {
    if (veil.alpha >= NEARLY_SOLID) return this
    val inked = copy(textSecondary = text.copy(alpha = QUIET_INK), highlight = highlight.copy(alpha = highlight.alpha * HIGHLIGHT_SHARE).compositeOver(background.copy(alpha = UNDER_HIGHLIGHT)))
    for (strength in STRENGTHS.filter { it >= from }) {
        val grounds = inked.copy(veil = background.copy(alpha = strength)).grounds(behind)
        if (grounds.all { contrastRatio(inked.textSecondary.compositeOver(it), it) >= READABLE_CONTRAST }) {
            return inked.copy(veil = background.copy(alpha = strength), ornamentText = readable(ornamentText, toward = text, on = grounds))
        }
    }
    error("No veil up to ${STRENGTHS.last()} makes the quiet words read over $behind in the theme with the page $background")
}

/** What words can stand on: the veil over each place of what lies [behind], each also under the highlight. */
internal fun QuranColors.grounds(behind: List<Color>): List<Color> = behind.flatMap { place ->
    val plain = veil.compositeOver(place)
    listOf(plain, highlight.compositeOver(plain))
}

/**
 * The brightest grey of the picture where a letter can stand (99 of 100 places are darker). The website backgrounds were measured on their upright frames, blurred by about the width of a
 * letter (2026-12-22); a background painted again is measured again. A painting is as bright as its hour.
 */
internal fun ScenePicture.brightest(tone: SkyTone): Color {
    val place = place
    return grey(
        when {
            place != null -> place.brightest
            this == ScenePicture.PlainSky -> .30f
            else -> PAINTED_NIGHT + (PAINTED_NOON - PAINTED_NIGHT) * tone.lit
        },
    )
}

private val WebPlace.brightest: Float get() = when (this) {
    WebPlace.Aqsa -> .61f
    WebPlace.AqsaBlue -> .57f
    WebPlace.Makkah -> .72f
    WebPlace.Madinah -> .80f
    WebPlace.Java -> .52f
    WebPlace.Sahel -> .47f
    WebPlace.Andalusia -> .58f
    WebPlace.Dusk -> .43f
    WebPlace.Fjord -> .45f
}

private fun grey(value: Float) = Color(value, value, value)

private const val PAINTED_NIGHT = .55f
private const val PAINTED_NOON = .92f

private val STRENGTHS = List(20) { .56f + it * .02f }
private const val PAPER_OVER_NIGHT = .85f
private const val PAPER_OVER_DAY = .73f
internal const val NEARLY_SOLID = .9f
private const val QUIET_INK = .82f
private const val UNDER_HIGHLIGHT = .55f
// The full gold of the highlight over a blue night turns olive.
private const val HIGHLIGHT_SHARE = .45f
