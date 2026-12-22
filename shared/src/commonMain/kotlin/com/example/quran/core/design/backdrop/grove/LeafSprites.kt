package com.example.quran.core.design.backdrop.grove

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The leaves of the grove, each drawn once into a small picture and then only turned and placed: several hundred shaded shapes in every frame would cost the page its smooth scrolling. The far ones
 * are soft, as a camera sees what stands behind the near branch.
 */
internal class LeafSprites(colors: GroveColors) {
    private val near = (colors.leaves + colors.underside).map { drawn(colors, it) }
    private val far = near.map(::softened)

    /** The upper side of [leaf], or its silver side while the wind has turned it over. */
    fun of(leaf: OliveLeaf, turned: Boolean, isFar: Boolean): ImageBitmap =
        (if (isFar) far else near)[if (turned) UNDERSIDE else (leaf.tint * UNDERSIDE).toInt().coerceAtMost(UNDERSIDE - 1)]

    companion object {
        /** The leaf inside its picture: it begins at [STALK] and is [LENGTH] long. */
        const val LENGTH = 230f
        val STALK = Offset(14f, 46f)
        private const val UNDERSIDE = 3
    }
}

private val PICTURE = IntSize(260, 92)
private const val HALF_WIDTH = 24f

private fun picture(size: IntSize, draw: DrawScope.() -> Unit) = ImageBitmap(size.width, size.height).also {
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(it), Size(size.width.toFloat(), size.height.toFloat()), draw)
}

// Two halves along the middle rib, one in the light and one in the shade, and the rib fading towards the tip.
private fun drawn(colors: GroveColors, leaf: Color): ImageBitmap = picture(PICTURE) {
    val lit = colors.lit(leaf)
    val shade = colors.shaded(leaf)
    val length = LeafSprites.LENGTH
    translate(LeafSprites.STALK.x, LeafSprites.STALK.y) {
        drawPath(half(-HALF_WIDTH), Brush.verticalGradient(listOf(leaf, lit), startY = -HALF_WIDTH, endY = 2f))
        drawPath(half(HALF_WIDTH), Brush.verticalGradient(listOf(shade, lerp(shade, leaf, .75f)), startY = -2f, endY = HALF_WIDTH))
        val rib = lerp(lit, Color(0xFFFFFFF0), .35f)
        val line = Path().apply { quadraticTo(length * .5f, -1.5f, length * .97f, 0f) }
        drawPath(line, Brush.horizontalGradient(listOf(rib.copy(alpha = .9f), rib.copy(alpha = .05f)), startX = 0f, endX = length), style = Stroke(2.2f))
    }
}

private fun half(width: Float) = Path().apply {
    val length = LeafSprites.LENGTH
    cubicTo(length * .22f, width * 1.12f, length * .62f, width * 1.2f, length, 0f)
    close()
}

// The average of the leaf laid at many places of a small disc: the same softness on every phone, also where a blur is not offered.
private fun softened(leaf: ImageBitmap): ImageBitmap = picture(PICTURE) {
    repeat(SOFT_COPIES) { i ->
        val away = SOFTNESS * sqrt((i + .5f) / SOFT_COPIES)
        val turn = i * GOLDEN_ANGLE
        drawImage(leaf, Offset(cos(turn) * away, sin(turn) * away), alpha = 1f / SOFT_COPIES, blendMode = BlendMode.Plus)
    }
}

private const val SOFTNESS = 13f
private const val SOFT_COPIES = 40
private const val GOLDEN_ANGLE = 2.3999632f
