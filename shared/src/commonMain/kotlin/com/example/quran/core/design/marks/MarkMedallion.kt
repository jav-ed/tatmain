package com.example.quran.core.design.marks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme

/**
 * The ground the tones of a mark are mixed into where it is gold of its own ([gold]): a deep bronze. Mixed into the green of the glass the shaded sides turned olive, and mixed into black they turned
 * grey in the themes whose gold is pale.
 */
fun shadeOf(gold: Color): Color = lerp(BRONZE, gold, GOLD_IN_SHADE)

/** A mark in gold on the dark glass of the theme. */
@Composable
fun MarkOnGlass(mark: Mark, side: Dp, modifier: Modifier = Modifier, drawOn: Boolean = false, wakeAfterDrawOn: Boolean = false, wake: Int = 0) {
    val gold = QuranTheme.colors.heroOrnament
    MarkCanvas(mark, side, shadeOf(gold), gold, modifier, drawOn, wakeAfterDrawOn, wake)
}

/** A mark in a circle (or another [shape]), [size] wide: gold on the dark glass of the theme with a fine golden edge, on light and dark pages alike. */
@Composable
fun MarkMedallion(
    mark: Mark,
    size: Dp,
    modifier: Modifier = Modifier,
    drawOn: Boolean = false,
    wakeAfterDrawOn: Boolean = false,
    wake: Int = 0,
    shape: Shape = CircleShape,
) {
    GlassMedallion(size, modifier, shape) { MarkOnGlass(mark, size * MARK_OF_MEDALLION, drawOn = drawOn, wakeAfterDrawOn = wakeAfterDrawOn, wake = wake) }
}

/** The dark glass of the theme with its fine golden edge, for a mark or the letters of a language in the middle of it. */
@Composable
internal fun GlassMedallion(size: Dp, modifier: Modifier, shape: Shape, content: @Composable BoxScope.() -> Unit) {
    val colors = QuranTheme.colors
    val glass = Brush.verticalGradient(listOf(colors.hero, colors.heroDeep))
    Box(modifier.size(size).background(glass, shape).border(EDGE, colors.heroOrnament.copy(alpha = EDGE_ALPHA), shape), contentAlignment = Alignment.Center, content = content)
}

private val BRONZE = Color(0xFF4A2800)
private const val GOLD_IN_SHADE = 0.12f

// The mark is a square inside the circle, with air round it.
private const val MARK_OF_MEDALLION = 0.68f
private val EDGE = 1.dp
private const val EDGE_ALPHA = 0.45f
