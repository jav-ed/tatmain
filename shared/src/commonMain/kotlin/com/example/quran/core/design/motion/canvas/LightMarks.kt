package com.example.quran.core.design.motion.canvas

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.roundToInt

/** Batch short strokes directly. A screen-wide path for moving pinpoints makes the renderer
 * rasterize and upload the empty space between them too. */
internal class LightMarks {
    private val lines = Array(8) { FloatArray(64) }
    private val used = IntArray(8)
    private val pen = Paint().apply { strokeCap = StrokeCap.Round }

    fun line(x: Float, y: Float, half: Float, opacity: Float, near: Boolean) {
        val band = (opacity * 4f).roundToInt().coerceIn(0, 4)
        if (band == 0) return
        val i = band - 1 + if (near) 4 else 0
        val start = used[i]
        if (start == lines[i].size) lines[i] = lines[i].copyOf(start * 2)
        val points = lines[i]
        points[start] = x - half
        points[start + 1] = y
        points[start + 2] = x + half
        points[start + 3] = y
        used[i] += 4
    }

    fun flush(scope: DrawScope, color: Color, thin: Float, thick: Float, thinOpacity: Float = 1f) {
        for ((i, points) in lines.withIndex()) {
            if (used[i] == 0) continue
            // Canvas takes a whole array. Park spare segments outside the viewport.
            points.fill(-2f * thick, used[i])
            val alpha = color.alpha * (i % 4 + 1) * .25f
            pen.color = color.copy(alpha = if (i < 4) alpha * thinOpacity else alpha)
            pen.strokeWidth = if (i < 4) thin else thick
            scope.drawContext.canvas.drawRawPoints(PointMode.Lines, points, pen)
            used[i] = 0
        }
    }
}
