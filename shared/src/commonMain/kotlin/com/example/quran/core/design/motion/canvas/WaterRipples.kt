package com.example.quran.core.design.motion.canvas

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** Touch positions stay relative to the water when the viewport changes. */
@Stable
class WaterRipples(private val capacity: Int = 8) {
    private data class Touch(val x: Float, val y: Float, val start: Float)
    private val touches = mutableStateListOf<Touch>()

    init {
        require(capacity > 0) { "A ripple field needs at least one touch slot, got $capacity" }
    }

    fun add(x: Float, y: Float, seconds: Float, paused: Boolean = false) {
        require(x in 0f..1f && y in 0f..1f && seconds.isFinite()) {
            "Expected normalized ripple position and finite time, got ($x, $y) at $seconds"
        }
        if (touches.size == capacity) touches.removeAt(0)
        touches.add(Touch(x, y, seconds - if (paused) .31f * RIPPLE_SECONDS else 0f))
    }

    internal fun clear() = touches.clear()

    fun draw(scope: DrawScope, horizon: Float, seconds: Float, color: Color, viewport: Size = scope.size) {
        with(scope) {
            for (i in touches.indices) {
                val point = touches[i]
                val phase = (seconds - point.start) / RIPPLE_SECONDS
                if (phase !in 0f..1f) continue
                val at = Offset(point.x * viewport.width, horizon + (viewport.height - horizon) * point.y)
                val width = viewport.minDimension * (0.13f + point.y * 0.18f)
                drawRipple(at, phase, width, color)
            }
        }
    }
}

internal const val RIPPLE_SECONDS = 2.2f

/** Three spreading wave fronts. Also used for small splashes where rain meets a lake. */
fun DrawScope.drawRipple(at: Offset, phase: Float, spread: Float, color: Color, rings: Int = 3) {
    require(rings in 1..8 && spread > 0) { "Invalid ripple spread $spread or ring count $rings" }
    repeat(rings) { index ->
        val t = (phase - index * 0.095f) / (1f - index * 0.095f)
        if (t <= 0f || t >= 1f) return@repeat
        val rx = spread * (1f - (1f - t) * (1f - t))
        val ry = 0.23f * rx
        val pen = (spread * 0.018f).coerceIn(0.52f, 1.5f)
        val ink = color.copy(alpha = color.alpha * (1f - t) * (1f - index * 0.18f))
        drawOval(ink, at - Offset(rx, ry), Size(rx * 2, ry * 2), style = Stroke(pen))
    }
}
