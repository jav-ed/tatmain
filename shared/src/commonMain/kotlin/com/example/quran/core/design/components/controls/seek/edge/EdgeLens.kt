package com.example.quran.core.design.components.controls.seek.edge

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.cache.LazyTable
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.controls.seek.lens.Ruler
import com.example.quran.core.design.components.controls.seek.lens.RulerTick
import com.example.quran.core.design.components.controls.seek.lens.SeekRuler
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.text.rememberNumberTexts
import com.example.quran.core.design.layout.AtMostTextScale
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranColors
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/** The test tag of the lens of the reader's edge slider. */
const val EDGE_LENS_TAG = "Edge lens"

/**
 * The lens of the reader's edge slider (owner, 2026-12-05, from the board "the mix"): a card of dark glass ([QuranColors.lens]) beside the finger, at its height, from just right of the edge to the side
 * of the page, so the finger never covers it and the eye does not travel from the fingertip to the middle of the screen. "Ayah", the number in large figures and "of 182" stand at its top; under them a ruler.
 * In the fast gear the ruler is the whole surah, a mark at each ten and the ends named, with a gold marker that travels; in the slow gear it is twenty ayat around the finger, a mark for each, under a gold
 * pointer that stays in the middle, and a thin line under it keeps the whole surah in view. The two cross-fade as the gear changes. At the first or the last ayah the card's rim turns gold.
 *
 * It takes no touch and says nothing to a screen reader (the edge says the ayah itself). Everything that moves is drawn from [hold], so a move composes nothing.
 */
@Composable
internal fun BoxScope.EdgeLens(hold: EdgeHold, words: SeekRuler, boxHeight: () -> Int) {
    val colors = QuranTheme.colors
    val fade = motionSpec<Float>(Motion.QUICK_MILLIS)
    // 1 in the slow gear, 0 in the fast one; read only while drawing.
    val zoom by animateFloatAsState(if (hold.fine) 1f else 0f, motionSpec(Motion.STANDARD_MILLIS), label = "edge lens zoom")
    val rim by animateColorAsState(if (hold.atEnd) colors.lensGold.copy(alpha = END_RIM_ALPHA) else colors.onLens.copy(alpha = if (colors.isDark) NIGHT_RIM_ALPHA else RIM_ALPHA), motionSpec(Motion.QUICK_MILLIS), label = "edge lens rim")
    val shape = RoundedCornerShape(CORNER)
    AnimatedVisibility(
        visible = hold.holding,
        modifier = Modifier
            .align(AbsoluteAlignment.TopLeft)
            .absolutePadding(left = EDGE_LENS_LEFT, right = Spacing.l)
            .widthIn(max = Spacing.readingColumn)
            .fillMaxWidth()
            // At the finger's height, held inside the box: read while placing, so a move only places it again.
            .offset { IntOffset(0, (hold.fingerY - HEIGHT.toPx() / 2f).roundToInt().coerceIn(0, (boxHeight() - HEIGHT.roundToPx()).coerceAtLeast(0))) },
        enter = fadeIn(fade) + scaleIn(motionSpec(Motion.QUICK_MILLIS), initialScale = 0.96f, transformOrigin = TransformOrigin(0f, 0.5f)),
        exit = fadeOut(fade),
    ) {
        // The figures follow the phone's text size up to a point: a lens as tall as the page helps nobody.
        AtMostTextScale(MAX_TEXT_SCALE) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(HEIGHT)
                    .shadow(LIFT, shape, ambientColor = SHADOW, spotColor = SHADOW)
                    .background(colors.lens, shape)
                    .border(HAIRLINE, rim, shape)
                    .testTag(EDGE_LENS_TAG)
                    .clearAndSetSemantics {},
            ) {
                LensRulers(hold, { zoom }, Modifier.matchParentSize())
                Box(Modifier.fillMaxWidth().padding(start = SIDE, end = SIDE, top = NUMBER_TOP).height(NUMBER_HEIGHT)) {
                    val typography = QuranTheme.typography
                    QuranText(words.caption, typography.caption, color = colors.lensQuiet, modifier = Modifier.align(Alignment.CenterStart))
                    QuranText(words.total, typography.caption, color = colors.lensQuiet, modifier = Modifier.align(Alignment.CenterEnd))
                }
            }
        }
    }
}

// The number and both rulers, drawn on one layer of their own from the hold: only this layer is drawn again at a move.
@Composable
private fun LensRulers(hold: EdgeHold, zoom: () -> Float, modifier: Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val labelStyle = remember(typography) { typography.caption.copy(fontSize = 11.5.sp, lineHeight = 14.sp, fontFeatureSettings = "lnum, tnum") }
    val numberStyle = remember(typography) { typography.figure.copy(fontSize = 40.sp, lineHeight = 44.sp) }
    val labels = rememberNumberTexts(labelStyle, hold.min, hold.max)
    val numbers = rememberNumberTexts(numberStyle, hold.min, hold.max)
    Canvas(modifier.graphicsLayer {}) {
        val z = zoom()
        if (z < 1f) wholeSurah(hold, labels, colors, 1f - z)
        if (z > 0f) twentyAyat(hold, labels, colors, z)
        val number = numbers[hold.step]
        drawText(number, color = colors.onLens, topLeft = Offset((size.width - number.size.width) / 2f, NUMBER_TOP.toPx() + (NUMBER_HEIGHT.toPx() - number.size.height) / 2f))
    }
}

// The fast gear: the whole surah from side to side, still, and a gold marker that travels along it.
private fun DrawScope.wholeSurah(hold: EdgeHold, labels: LazyTable<TextLayoutResult>, colors: QuranColors, alpha: Float) {
    val inner = size.width - 2 * SIDE.toPx()
    val dpPerStep = inner / density / (hold.max - hold.min)
    val middle = (hold.min + hold.max) / 2f
    val x = { step: Float -> SIDE.toPx() + (step - hold.min) / (hold.max - hold.min) * inner }
    val marks = Ruler.marks(middle, dpPerStep, hold.min, hold.max, halfWidthDp = inner / density / 2f + 1f)
    ticks(marks.ticks, x, colors, alpha)
    val named = marks.labels.map { it.step }.toMutableSet()
    // The ends are always named, unless a number of the ruler already stands there.
    for (end in intArrayOf(hold.min, hold.max)) if (named.none { abs(x(it.toFloat()) - x(end.toFloat())) < END_LABEL_ROOM.toPx() }) named += end
    for (step in named) label(labels[step], x(step.toFloat()), colors, alpha)
    pointer(x(hold.step.toFloat()), colors, alpha)
}

// The slow gear: twenty ayat across, gliding under a pointer that stays in the middle, and under them the whole surah as a hairline with the window that is shown on it.
private fun DrawScope.twentyAyat(hold: EdgeHold, labels: LazyTable<TextLayoutResult>, colors: QuranColors, alpha: Float) {
    val inner = size.width - 2 * SIDE.toPx()
    val dpPerStep = inner / density / ZOOM_SPAN
    val middle = size.width / 2f
    val x = { step: Float -> middle + (step - hold.position) * dpPerStep * density }
    val marks = Ruler.marks(hold.position, dpPerStep, hold.min, hold.max, halfWidthDp = inner / density / 2f)
    ticks(marks.ticks, x, colors, alpha, fadeEdges = true)
    for (label in marks.labels) label(labels[label.step], x(label.step.toFloat()), colors, alpha * faded(x(label.step.toFloat()), size.width))
    pointer(middle, colors, alpha)
    // The whole surah under it: a faint line from side to side, the twenty ayat on it a little brighter, and the place of the finger in gold.
    val y = size.height - OVERVIEW_BOTTOM.toPx()
    val left = SIDE.toPx()
    val share = { step: Float -> left + ((step - hold.min) / (hold.max - hold.min)).coerceIn(0f, 1f) * inner }
    drawLine(colors.onLens.copy(alpha = OVERVIEW_ALPHA * alpha), Offset(left, y), Offset(left + inner, y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(colors.onLens.copy(alpha = WINDOW_ALPHA * alpha), Offset(share(hold.position - ZOOM_SPAN / 2f), y), Offset(share(hold.position + ZOOM_SPAN / 2f), y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(colors.lensGold.copy(alpha = alpha), Offset(share(hold.position), y - 3.dp.toPx()), Offset(share(hold.position), y + 3.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
}

private fun DrawScope.ticks(ticks: List<RulerTick>, x: (Float) -> Float, colors: QuranColors, alpha: Float, fadeEdges: Boolean = false) {
    val baseline = BASELINE.toPx()
    for (tick in ticks) {
        val at = x(tick.step.toFloat())
        val ink = if (tick.isEnd) END_TICK_ALPHA else (TICK_ALPHA + TICK_ALPHA_STEP * tick.level).coerceAtMost(1f) * tick.alpha
        val height = (if (tick.isEnd) END_TICK else TICK_HEIGHTS[tick.level]).dp.toPx()
        drawLine(colors.onLens.copy(alpha = ink * alpha * (if (fadeEdges) faded(at, size.width) else 1f)), Offset(at, baseline), Offset(at, baseline - height), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
    }
}

private fun DrawScope.label(text: TextLayoutResult, x: Float, colors: QuranColors, alpha: Float) =
    drawText(text, color = colors.lensQuiet.copy(alpha = colors.lensQuiet.alpha * alpha), topLeft = Offset(x - text.size.width / 2f, BASELINE.toPx() + LABEL_TOP.toPx()))

// The pointer: the one gold mark of the card, a little taller than the ticks and with a soft glow, so the eye finds it at once.
private fun DrawScope.pointer(x: Float, colors: QuranColors, alpha: Float) {
    val baseline = BASELINE.toPx()
    drawLine(colors.lensGold.copy(alpha = GLOW_ALPHA * alpha), Offset(x, baseline + 2.dp.toPx()), Offset(x, baseline - POINTER.dp.toPx()), strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
    drawLine(colors.lensGold.copy(alpha = alpha), Offset(x, baseline + 2.dp.toPx()), Offset(x, baseline - POINTER.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
}

// The two sides of the gliding ruler fade away, so it reads as going on and not as cut off.
private fun faded(x: Float, width: Float): Float = (minOf(x, width - x) / (width * EDGE_FADE)).coerceIn(0f, 1f)

/** Where the lens starts from the left: beside the finger on the edge, never under it. */
internal val EDGE_LENS_LEFT: Dp = 56.dp
private val HEIGHT = 140.dp
private val CORNER = 20.dp
private val SIDE = 18.dp
private val NUMBER_TOP = 12.dp
private val NUMBER_HEIGHT = 46.dp
private val BASELINE = 92.dp
private val LABEL_TOP = 6.dp
private val OVERVIEW_BOTTOM = 12.dp
private val END_LABEL_ROOM = 24.dp
private val LIFT = 16.dp
private val SHADOW = Color.Black.copy(alpha = 0.5f)
private const val ZOOM_SPAN = 20f
private const val MAX_TEXT_SCALE = 1.15f
// On a dark page the lens is only a step lighter than the page, so its rim does more of the work of setting it apart.
private const val RIM_ALPHA = 0.08f
private const val NIGHT_RIM_ALPHA = 0.16f
private const val END_RIM_ALPHA = 0.7f
private const val EDGE_FADE = 0.12f
private const val OVERVIEW_ALPHA = 0.1f
private const val WINDOW_ALPHA = 0.3f
private const val GLOW_ALPHA = 0.25f

// The length (dp) of the ticks of each unit of the ruler, from one step up, and of the ends of the surah; the pointer is longer than all of them.
private val TICK_HEIGHTS = floatArrayOf(7f, 8f, 10f, 13f, 15f, 17f, 19f, 21f)
private const val END_TICK = 20f
private const val POINTER = 30f
private const val TICK_ALPHA = 0.35f
private const val TICK_ALPHA_STEP = 0.1f
private const val END_TICK_ALPHA = 0.9f
