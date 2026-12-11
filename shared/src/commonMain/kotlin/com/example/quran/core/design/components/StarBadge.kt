package com.example.quran.core.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.components.text.QuranText
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * An eight-pointed star with a number inside: the shape the Mushaf uses for its markers. It numbers the
 * surahs in the list and the ayat in the reader. [number] is shown as given, the caller chooses the digits.
 */
@Composable
fun StarBadge(
    number: String,
    size: Dp,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    ornament: Color = QuranTheme.colors.ornament,
    fill: Color = Color.Unspecified,
) {
    // Saving an ayah lets the gold come in instead of switching on. With no fill the star is filled with nothing, so the first colour is invisible.
    val shownFill by animateColorAsState(if (fill == Color.Unspecified) ornament.copy(alpha = 0f) else fill, motionSpec(Motion.STANDARD_MILLIS))
    // A star that is filled while the reader looks settles into its place from a little smaller, without overshooting. One that is
    // filled when it comes into view (a saved ayah scrolling in) does not move at all.
    val filled = fill != Color.Unspecified
    val reduced = LocalSystemReducesMotion.current
    val settle = remember { Animatable(1f) }
    var wasFilled by remember { mutableStateOf(filled) }
    LaunchedEffect(filled) {
        if (filled && !wasFilled && !reduced) {
            settle.snapTo(SETTLE_FROM)
            settle.animateTo(1f, tween(Motion.SLOW_MILLIS, easing = FastOutSlowInEasing))
        }
        wasFilled = filled
    }
    Box(modifier = modifier.size(size).graphicsLayer { scaleX = settle.value; scaleY = settle.value }, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val star = eightPointedStar(center = Offset(this.size.width / 2, this.size.height / 2), outerRadius = this.size.minDimension / 2)
            drawPath(star, shownFill)
            drawPath(star, ornament, style = Stroke(width = 1.25.dp.toPx()))
        }
        QuranText(text = number, style = textStyle, color = QuranTheme.colors.text)
    }
}

/**
 * An eight-pointed star as one outline: sixteen points alternating between the outer and the inner radius.
 * The inner radius at 0.74 of the outer one gives the plump, calm star of Islamic ornament, not a sharp one.
 */
fun DrawScope.eightPointedStar(center: Offset, outerRadius: Float): Path {
    val innerRadius = outerRadius * INNER_RADIUS_RATIO
    val path = Path()
    for (point in 0 until STAR_VERTICES) {
        val radius = if (point % 2 == 0) outerRadius else innerRadius
        // Start at the top and walk around, 22.5 degrees per vertex.
        val angle = -PI / 2 + point * (2 * PI / STAR_VERTICES)
        val x = center.x + radius * cos(angle).toFloat()
        val y = center.y + radius * sin(angle).toFloat()
        if (point == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private const val SETTLE_FROM = 0.86f
private const val STAR_VERTICES = 16
private const val INNER_RADIUS_RATIO = 0.74f
