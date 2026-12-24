package com.example.quran.feature.calendar.month.sky

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.quran.core.calendar.MoonPhase
import com.example.quran.core.calendar.MoonShape
import com.example.quran.resources.Res
import com.example.quran.resources.moon_face
import org.jetbrains.compose.resources.imageResource
import kotlin.math.abs

/**
 * The moon of a night, [age] days after the new moon: our own painted face (Code/Development/Design/Moon/moon_face.py), of which the lit part is drawn bright and the rest in the blue of
 * the night. [light] is how much of the light around it shows, 0 to 1. [age] is read while drawing, so the moon can move from one night to another without recomposing. It is the mean moon of [MoonPhase], a picture and never a claim that a new
 * moon was seen, so it has no words of its own for a screen reader.
 */
@Composable
internal fun MoonDisc(age: () -> Double, modifier: Modifier = Modifier, light: () -> Float = { 1f }) {
    val face = imageResource(Res.drawable.moon_face)
    val lit = remember { Path() }
    Canvas(modifier) {
        val shape = MoonPhase.atAge(age())
        glow(shape.lit, light())
        moon(face, shape, lit, EDGE_STEPS)
    }
}

/** The same moon small, for a day of the grid. [face] is [rememberSmallMoonFace], shared by the whole grid. */
@Composable
internal fun SmallMoon(face: ImageBitmap, shape: MoonShape, modifier: Modifier = Modifier) {
    val lit = remember { Path() }
    Canvas(modifier) { moon(face, shape, lit, edgeSteps = 1) }
}

/** The face at a quarter of its size. Drawn straight from the large picture at 28 dp, most of its pixels would be skipped and the seas would turn into speckles. */
@Composable
internal fun rememberSmallMoonFace(): ImageBitmap {
    val face = imageResource(Res.drawable.moon_face)
    return remember(face) { face.halved().halved() }
}

private fun ImageBitmap.halved(): ImageBitmap {
    val half = ImageBitmap(width / 2, height / 2)
    Canvas(half).drawImageRect(this, dstSize = IntSize(half.width, half.height), paint = Paint().apply { filterQuality = FilterQuality.Medium })
    return half
}

private fun DrawScope.moon(face: ImageBitmap, shape: MoonShape, path: Path, edgeSteps: Int) {
    val side = size.minDimension
    val corner = Offset((size.width - side) / 2, (size.height - side) / 2)
    face(face, corner, side, NIGHT_SIDE)
    // The edge between light and night is soft on a ball: a few outlines close together, each a little brighter, and the last one whole.
    for (step in 0 until edgeSteps) {
        val behind = (edgeSteps - 1 - step) * EDGE_STEP
        path.litPart(shape, corner, side, behind)
        clipPath(path) { face(face, corner, side, filter = null, alpha = if (step == edgeSteps - 1) 1f else STEP_ALPHA) }
    }
}

private fun DrawScope.face(face: ImageBitmap, corner: Offset, side: Float, filter: ColorFilter?, alpha: Float = 1f) =
    drawImage(face, dstOffset = IntOffset(corner.x.toInt(), corner.y.toInt()), dstSize = IntSize(side.toInt(), side.toInt()), alpha = alpha, colorFilter = filter, filterQuality = FilterQuality.Medium)

// The light around the moon grows with the moon: a new moon has almost none.
private fun DrawScope.glow(lit: Float, share: Float) {
    val radius = size.minDimension * GLOW_REACH
    val light = GLOW * (GLOW_AT_NEW + (1 - GLOW_AT_NEW) * lit) * share
    drawCircle(Brush.radialGradient(0f to MOONLIGHT.copy(alpha = light), .36f to MOONLIGHT.copy(alpha = light), .62f to MOONLIGHT.copy(alpha = light * .32f), 1f to Color.Transparent, center = center, radius = radius), radius)
}

/**
 * The lit part: half of the rim on the side of the sun and back along the edge of the light, which on a ball is half an ellipse. It bulges to the dark side when more than half is lit.
 * [behind] moves that edge a little into the night. A growing moon is lit on the right and a shrinking one on the left, as it is seen north of the tropics.
 */
private fun Path.litPart(shape: MoonShape, corner: Offset, side: Float, behind: Float) {
    val sunSide = if (shape.waxing) 1f else -1f
    val bulge = (2 * shape.lit - 1 + behind).coerceIn(-1f, 1f)
    val radius = side / 2
    val center = corner + Offset(radius, radius)
    // An ellipse of no width has no arc.
    val half = maxOf(abs(bulge), THINNEST) * radius
    rewind()
    arcTo(Rect(corner, Size(side, side)), startAngleDegrees = -90f, sweepAngleDegrees = 180f * sunSide, forceMoveTo = true)
    arcTo(Rect(center.x - half, corner.y, center.x + half, corner.y + side), startAngleDegrees = 90f, sweepAngleDegrees = 180f * sunSide * (if (bulge >= 0) 1f else -1f), forceMoveTo = false)
    close()
}

private val MOONLIGHT = Color(0xFFBED6F5)
private const val GLOW = 0.26f
private const val GLOW_AT_NEW = 0.25f
private const val GLOW_REACH = 1.25f

// The night side in the blue of the sky, as in the shader of the Moon background.
private val NIGHT_SIDE = ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(.06f, .11f, .215f, 1f) })
private const val EDGE_STEPS = 12
private const val EDGE_STEP = 0.008f
private const val STEP_ALPHA = 0.16f
private const val THINNEST = 0.001f
