package com.example.quran.core.design.scene.time

import androidx.compose.ui.graphics.Color
import com.example.quran.core.design.theme.READABLE_CONTRAST
import com.example.quran.core.design.theme.contrastRatio

/**
 * What the text of the home is written in over a sky that changes with the hour. With a sky that is one of five fixed colors the ink can be one of two fixed colors; with a sky that
 * passes through every color in between there are hours where neither ink reads on its own, so the finder picks the better of the two inks and, where that is not enough, lays a veil
 * of the opposite color under the text: [topVeil] under the date, [bottomVeil] under the pill about the next prayer, each only as strong as the text needs. [veil] is the color of both.
 */
class SceneInk private constructor(
    val ink: Color,
    /** The ink of the quieter lines: the same color, a little less of it. */
    val inkQuiet: Color,
    val veil: Color,
    val topVeil: Float,
    val bottomVeil: Float,
    /** Whether the ink is the light one, which means the picture is dark behind the text and the system bars keep light icons. */
    val isLight: Boolean,
) {
    companion object {
        /**
         * The ink for a picture whose sky at [share] of the height of the screen is [skyAt] and whose land under the prayer line is [ground]. Both inks are tried with the lightest veil
         * that makes the text read; the one that needs the lighter veil wins, and where both read equally well the one that reads better. [wordsBottom] is where the date ends as laid out, as a
         * share of the height (0 before it is laid out): a date that ends lower than the layout of a phone is assumed to (a larger text size, a short screen) has its foot checked as well, and
         * then it may lie over the [subject] of the picture (its tree, its palms), so every place from where the subject begins is checked against that too.
         */
        fun choose(skyAt: (Float) -> Color, ground: Color, wordsBottom: Float, subject: InkSubject? = null): SceneInk {
            val spots = spotsFor(wordsBottom)
            val overSubject = subject?.takeIf { wordsBottom >= it.top }
            val best = listOf(DARK, LIGHT)
                .map { option ->
                    val top = lightestVeil { topMargin(option, it, skyAt, spots, overSubject) }
                    val bottom = lightestVeil { bottomMargin(option, it, ground) }
                    Candidate(option, top.veil, bottom.veil, minOf(top.margin, bottom.margin))
                }
                // The ones that read come first, the lighter veil first among them, and among the ones that cannot read the one that comes closest.
                .minWith(compareBy<Candidate>({ !it.reads }, { if (it.reads) maxOf(it.top, it.bottom) else 0f }, { -it.margin }))
            val ink = best.option.ink
            return SceneInk(ink, ink.copy(alpha = QUIET_SHARE), best.option.veil, best.top, best.bottom, isLight = best.option === LIGHT)
        }

        /**
         * The ink for words that stand on a band of a picture rather than on the whole screen (the head of the player): [shares] are where the lines stand, as shares of the height of the whole
         * picture, each checked in the quiet ink at the size of small text, and over the [subject] where it rises behind them. There is no prayer line, so there is no veil at the bottom.
         */
        fun chooseOver(skyAt: (Float) -> Color, shares: List<Float>, subject: InkSubject? = null): SceneInk {
            require(shares.isNotEmpty()) { "The ink of a band is chosen for the lines that stand on it, and none were given" }
            val spots = shares.map { Spot(it, READABLE_CONTRAST, QUIET_SHARE) }
            val best = listOf(DARK, LIGHT)
                .map { option ->
                    val top = lightestVeil { topMargin(option, it, skyAt, spots, subject) }
                    Candidate(option, top.veil, 0f, top.margin)
                }
                .minWith(compareBy<Candidate>({ !it.reads }, { if (it.reads) it.top else 0f }, { -it.margin }))
            val ink = best.option.ink
            return SceneInk(ink, ink.copy(alpha = QUIET_SHARE), best.option.veil, best.top, 0f, isLight = best.option === LIGHT)
        }
    }
}

/** The main thing a picture draws, a tree or the palms: its [color] under the light of the moment and the share of the height [top] where it begins. */
class InkSubject(val color: Color, val top: Float)

/** An ink and the veil that lifts it, the opposite color of the ink. */
private class Option(val ink: Color, val veil: Color)

private class Candidate(val option: Option, val top: Float, val bottom: Float, val margin: Double) {
    val reads: Boolean get() = margin >= 1.0
}

private class Veiled(val veil: Float, val margin: Double)

/** A place on the screen where the home puts ink: how far down it is (a share of the height), the contrast it needs and how much of the ink it is drawn in. */
private class Spot(val share: Float, val floor: Double, val inkShare: Float)

// The ink and the veils are the cream and the dark of the home's text; the veils are the opposite colors, a warm paper and a deep blue.
private val DARK = Option(ink = Color(0xFF1F2420), veil = Color(0xFFFFFAEB))
private val LIGHT = Option(ink = Color(0xFFF7EFDC), veil = Color(0xFF080E1A))

// WCAG asks 3 for large text and an icon; the same small cushion that READABLE_CONTRAST puts on 4.5 is put on it. The share of the quiet ink is what the quiet lines of the home keep.
private const val LARGE_CONTRAST = 3.1
private const val QUIET_SHARE = 0.9f
private const val VEIL_STEP = 0.04f
// A pale dawn over dark firs can need more than half shade under a tall date or the player.
private const val VEIL_MAX = 0.68f

// The text of the home as the layout of a phone puts it (a status bar of 32 dp, the date from 108 dp below it with a figure of 96 sp, a screen of 852 dp), as shares of the height of the
// screen: the button in the corner, the figure of the date (large) from its top to its foot, the month, and the quiet line with a second place under it for a larger text size.
private val TOP_SPOTS = listOf(
    Spot(0.06f, LARGE_CONTRAST, 1f),
    Spot(0.19f, LARGE_CONTRAST, 1f),
    Spot(0.23f, LARGE_CONTRAST, 1f),
    Spot(0.27f, LARGE_CONTRAST, 1f),
    Spot(0.30f, READABLE_CONTRAST, 1f),
    Spot(0.335f, READABLE_CONTRAST, QUIET_SHARE),
    Spot(0.37f, READABLE_CONTRAST, QUIET_SHARE),
)

// The foot of the date as laid out is one more place when it stands lower than the lowest of them: the last line there is the quiet one.
private fun spotsFor(wordsBottom: Float): List<Spot> =
    if (wordsBottom > TOP_SPOTS.last().share) TOP_SPOTS + Spot(wordsBottom, READABLE_CONTRAST, QUIET_SHARE) else TOP_SPOTS

private fun topMargin(option: Option, veil: Float, skyAt: (Float) -> Color, spots: List<Spot>, subject: InkSubject?): Double = spots.minOf { spot ->
    val onSky = marginOver(option, veil, skyAt(spot.share), spot)
    if (subject != null && spot.share >= subject.top) minOf(onSky, marginOver(option, veil, subject.color, spot)) else onSky
}

private fun marginOver(option: Option, veil: Float, background: Color, spot: Spot): Double {
    val behind = mixed(background, option.veil, veil)
    return contrastRatio(mixed(behind, option.ink, spot.inkShare), behind) / spot.floor
}

// The pill about the next prayer stands over the land at the bottom: its first tier in the full ink and its second (the time left) in the quiet ink, at the size of the small lines. The quiet one is
// the weaker of the two, so it is the one that has to read.
private val BOTTOM_SPOT = Spot(share = 1f, floor = READABLE_CONTRAST, inkShare = QUIET_SHARE)

private fun bottomMargin(option: Option, veil: Float, ground: Color): Double = marginOver(option, veil, ground, BOTTOM_SPOT)

/** The lightest veil, in steps, at which [margin] reaches 1; the strongest veil and what it reaches when none does. */
private inline fun lightestVeil(margin: (Float) -> Double): Veiled {
    var step = 0
    while (true) {
        val veil = (step * VEIL_STEP).coerceAtMost(VEIL_MAX)
        val reached = margin(veil)
        if (reached >= 1.0 || veil >= VEIL_MAX) return Veiled(veil, reached)
        step++
    }
}
