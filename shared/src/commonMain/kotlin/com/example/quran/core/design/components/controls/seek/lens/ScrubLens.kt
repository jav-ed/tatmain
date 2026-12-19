package com.example.quran.core.design.components.controls.seek.lens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.text.rememberNumberTexts
import com.example.quran.core.design.layout.AtMostTextScale
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.roundToInt

/** The test tag of the lens that rises over a seek bar while a finger is on it, see [SeekRuler]. */
const val SCRUB_LENS_TAG = "Seek ruler"

/**
 * The words of the lens of a seek bar: [caption] stands before the number the finger is at ("Ayah"), [total] after it ("of 286"), and [hint] tells a finger that has not found it yet that going up
 * steers finer ("Slide up to go ayah by ayah"). They are our own words and the bar owner's choice, the lens has none of its own; the hint shows only on a bar that can zoom ([ScrubGear.canZoom]).
 */
class SeekRuler(val caption: String, val total: String, val hint: String)

/**
 * The lens of a seek bar with a ruler: while a finger is on the bar, a piece of dark glass stands over it (it is the one thing that matters at that moment) with the number
 * the finger is at in large figures, and under it the ruler of the surah, the zoomed view of the bar, whose ticks stretch apart as the finger goes up (see [ScrubGear] and [Ruler]). It does not take
 * a touch and has no words for a screen reader (the bar says the step itself), it fades in and out at the pace of [motionSpec] and the last place of the finger stays on it while it fades out.
 * It takes no room: it stands over what is above the bar, so the page under it does not move under the finger.
 *
 * The card is composed when the finger comes and again when it goes, and never for a move: the figures and the ruler are drawn from the [scrub] state, which the drawing reads (Design/Navigation/ayah_Scrubber.md).
 */
@Composable
internal fun BoxScope.ScrubLens(scrub: ScrubState, min: Int, max: Int, coarseDpPerStep: Float, words: SeekRuler) {
    FloatingLens(scrub.holding) { LensCard(scrub, min, max, coarseDpPerStep, words) }
}

@Composable
internal fun BoxScope.FloatingLens(visible: Boolean, content: @Composable () -> Unit) {
    val fade = motionSpec<Float>(Motion.QUICK_MILLIS)
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.align(Alignment.TopStart).aboveTheBar(),
        enter = fadeIn(fade) + slideInVertically(motionSpec(Motion.QUICK_MILLIS)) { it / 8 },
        exit = fadeOut(fade),
    ) { content() }
}

// The card takes no height in the bar (the bar does not grow when it comes) and stands as wide as the bar, a gap above the top of it, so the finger on the bar does not cover it.
private fun Modifier.aboveTheBar(): Modifier = layout { measurable, constraints ->
    val card = measurable.measure(Constraints(minWidth = constraints.maxWidth, maxWidth = constraints.maxWidth))
    layout(card.width, 0) { card.place(0, -(card.height + LENS_GAP.roundToPx())) }
}

@Composable
private fun LensCard(scrub: ScrubState, min: Int, max: Int, coarseDpPerStep: Float, words: SeekRuler) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val shape = RoundedCornerShape(CORNER)
    // The lens is a drawing of a fixed size: its figures follow the text size of the phone up to a point (a card as tall as the page helps nobody).
    AtMostTextScale(MAX_TEXT_SCALE) {
        LensSurface(
            Modifier.fillMaxWidth().height(HEIGHT)
                // It floats over the page: a shadow under it, and a thin gold edge for the night, where the ayah card behind it is the same blue as the lens (measured 2026-11-06: tones 1.01 to 1),
                // so that without the edge the lens is only its lattice. `shadow` also cuts the card to its shape.
                .shadow(LIFT, shape, ambientColor = SHADOW, spotColor = SHADOW)
                .border(EDGE, colors.heroOrnament.copy(alpha = EDGE_ALPHA), shape)
                .testTag(SCRUB_LENS_TAG).clearAndSetSemantics {},
        ) {
            // Dark themes lighten what floats: the lens is lifted by a tenth of its own ink, so it stands out from the ayah card behind it (1.11 to 1 without it), and its figures and numbers keep above 5 to 1.
            if (colors.isDark) Box(Modifier.matchParentSize().background(colors.onHero.copy(alpha = NIGHT_LIFT)))
            RulerCanvas(scrub, coarseDpPerStep, min, max, Modifier.matchParentSize())
            Box(Modifier.fillMaxWidth().padding(start = SIDE, end = SIDE, top = NUMBER_TOP).height(NUMBER_HEIGHT)) {
                QuranText(words.caption, typography.caption, color = colors.heroOrnament, modifier = Modifier.align(Alignment.CenterStart))
                QuranText(words.total, typography.caption, color = colors.heroOrnament, modifier = Modifier.align(Alignment.CenterEnd))
            }
            // The hint is for a finger that is still on the bar: it fades out as the finger goes up and finds out for itself.
            if (ScrubGear.canZoom(coarseDpPerStep)) {
                QuranText(
                    words.hint,
                    typography.caption,
                    color = colors.heroQuiet,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = HINT_BOTTOM).graphicsLayer { alpha = (1f - ScrubGear.zoom(scrub.liftDp) * HINT_FADE).coerceIn(0f, 1f) },
                )
            }
        }
    }
}

// The ticks stand on a baseline, the numbers hang under it, and the pointer in the middle does not move while the ruler does. The number the finger is at stands above the ticks, in the middle, in figures of one
// width so that it does not shake as it counts. All of it is drawn from the state of the finger: the figures are laid out once for each number and kept ([rememberNumberTexts]; a surah has at most 286), so a move
// only draws them.
@Composable
private fun RulerCanvas(scrub: ScrubState, coarseDpPerStep: Float, min: Int, max: Int, modifier: Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val labelStyle = remember(typography) { typography.caption.copy(fontSize = 11.5.sp, lineHeight = 14.sp, fontFeatureSettings = "lnum, tnum") }
    val numberStyle = remember(typography) { typography.figure.copy(fontSize = 34.sp, lineHeight = 38.sp) }
    val labels = rememberNumberTexts(labelStyle, min, max)
    val numbers = rememberNumberTexts(numberStyle, min, max)
    // A layer of its own: the card under the ruler (the gradient, the lattice, the frame) stays as it was recorded, and only the ruler is recorded again at a move.
    Canvas(modifier.graphicsLayer {}) {
        val position = scrub.position
        val dpPerStep = ScrubGear.dpPerStep(ScrubGear.zoom(scrub.liftDp), coarseDpPerStep)
        val middle = size.width / 2f
        val baseline = BASELINE.toPx()
        val marks = Ruler.marks(position, dpPerStep, min, max, halfWidthDp = middle / density)
        for (tick in marks.ticks) {
            val x = middle + tick.offsetDp.dp.toPx()
            val color = if (tick.isEnd) colors.onHero else colors.onHero.copy(alpha = (TICK_ALPHA + TICK_ALPHA_STEP * tick.level).coerceAtMost(1f) * tick.alpha)
            val height = if (tick.isEnd) END_TICK else TICK_HEIGHTS[tick.level]
            drawLine(color.fadedAtTheEnds(x, size.width), Offset(x, baseline), Offset(x, baseline - height.dp.toPx()), strokeWidth = (if (tick.isEnd) END_STROKE else STROKE).dp.toPx(), cap = StrokeCap.Round)
        }
        for (label in marks.labels) {
            val x = middle + label.offsetDp.dp.toPx()
            val text = labels[label.step]
            drawText(text, color = colors.heroQuiet.fadedAtTheEnds(x, size.width), topLeft = Offset(x - text.size.width / 2f, baseline + LABEL_TOP.toPx()))
        }
        drawLine(colors.heroOrnament, Offset(middle, baseline + POINTER_FOOT.dp.toPx()), Offset(middle, baseline - POINTER.dp.toPx()), strokeWidth = POINTER_STROKE.dp.toPx(), cap = StrokeCap.Round)
        val number = numbers[position.roundToInt()]
        drawText(number, color = colors.onHero, topLeft = Offset(middle - number.size.width / 2f, NUMBER_TOP.toPx() + (NUMBER_HEIGHT.toPx() - number.size.height) / 2f))
    }
}

// The two ends of the ruler fade away, so it reads as a wheel that goes on and not as a strip cut off: the ink of a mark is faded by how near the mark stands to the edge, over the first and the last [FADE]
// of the width. It is the mark's own ink and not a mask over the whole card, which would need the card drawn on a layer of its own and blended at every frame.
private fun Color.fadedAtTheEnds(x: Float, width: Float): Color = copy(alpha = alpha * (minOf(x, width - x) / (width * FADE)).coerceIn(0f, 1f))

private val HEIGHT = 136.dp
private val CORNER = 20.dp
internal val LENS_GAP = 14.dp
private val SIDE = 24.dp
private val NUMBER_TOP = 12.dp
private val NUMBER_HEIGHT = 38.dp
private val BASELINE = 80.dp
private val LABEL_TOP = 5.dp

// The hint stands between the numbers of the ruler and the gold frame of the card, clear of both: the frame is a step of the spacing in from the edge and 1 dp thick (see LensSurface), then 6 dp of air.
private val HINT_BOTTOM = Spacing.s + 1.dp + 6.dp

// The lens floats: its height above the page (the size of the shadow), the shadow, and the edge of the card.
private val LIFT = 12.dp
private val SHADOW = Color.Black.copy(alpha = 0.4f)
private val EDGE = 1.dp
private const val EDGE_ALPHA = 0.55f
private const val NIGHT_LIFT = 0.1f
private const val MAX_TEXT_SCALE = 1.15f
private const val HINT_FADE = 2.5f
private const val FADE = 0.14f

// The length (dp) of the ticks of each unit of the ruler, from one step up, and of the ends of the surah; the pointer is longer than all of them, and under the baseline by its foot.
private val TICK_HEIGHTS = floatArrayOf(7f, 8.5f, 11f, 14f, 17f, 20f, 23f, 26f)
private const val END_TICK = 28f
private const val POINTER = 28f
private const val POINTER_FOOT = 3f
private const val STROKE = 1.6f
private const val END_STROKE = 2.4f
private const val POINTER_STROKE = 3f
private const val TICK_ALPHA = 0.45f
private const val TICK_ALPHA_STEP = 0.07f
