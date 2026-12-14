package com.example.quran.core.design.motion.canvas

import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.ceil
import kotlin.math.sqrt

/** Keep only the illustrated part of a static layer. Bound memory on high-density phones and tablets. */
internal class CanvasStrip(private val image: ImageBitmap, private val origin: Offset, private val ratio: Float) {
    fun draw(scope: DrawScope, x: Float = 0f) = with(scope) {
        scale(1f / ratio, 1f / ratio, Offset.Zero) { drawImage(image, (origin + Offset(x, 0f)) * ratio) }
    }
}

internal fun CacheDrawScope.cacheStrip(topShare: Float, paint: DrawScope.() -> Unit): CanvasStrip =
    rasterStrip(size, layoutDirection, topShare, 1f, 0f, 1f, paint)

internal fun DrawScope.cacheStrip(
    topShare: Float, bottomShare: Float = 1f, left: Float = 0f, right: Float = 1f, paint: DrawScope.() -> Unit,
): CanvasStrip = rasterStrip(size, layoutDirection, topShare, bottomShare, left, right, paint)

private fun Density.rasterStrip(
    size: Size, layoutDirection: LayoutDirection, topShare: Float, bottomShare: Float,
    left: Float, right: Float, paint: DrawScope.() -> Unit,
): CanvasStrip {
    require(left >= 0f && right <= 1f && left < right) { "Invalid horizontal strip bounds $left..$right" }
    require(topShare >= 0f && topShare < bottomShare && bottomShare <= 1f && size.minDimension > 0f) {
        "A drawing strip needs a positive viewport and ordered edges in [0,1], got $size at $topShare..$bottomShare"
    }
    val origin = Offset(size.width * left, size.height * topShare)
    // At most one million pixels per full-size drawing, scaled down in proportion to this strip.
    val ratio = minOf(1f, sqrt(1_000_000f / (size.width * size.height)))
    val tile = ImageBitmap(ceil(size.width * (right - left) * ratio).toInt(), ceil(size.height * (bottomShare - topShare) * ratio).toInt())
    CanvasDrawScope().draw(this, layoutDirection, Canvas(tile), size) {
        scale(ratio, ratio, Offset.Zero) { translate(-origin.x, -origin.y, block = paint) }
    }
    tile.prepareToDraw()
    return CanvasStrip(tile, origin, ratio)
}
