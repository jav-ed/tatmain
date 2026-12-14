package com.example.quran.core.design.motion

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp

/** Reveal to the farthest corner from a point in local pixels. The caller owns the animation clock. */
internal fun Modifier.circularReveal(origin: Offset, ripple: Color? = null, progress: () -> Float): Modifier = drawWithCache {
    val reach = Offset(maxOf(origin.x, size.width - origin.x), maxOf(origin.y, size.height - origin.y)).getDistance()
    val path = Path()
    val rim = Stroke(1.dp.toPx())
    val echo = Stroke(.75.dp.toPx())
    onDrawWithContent {
        val t = progress()
        if (t >= 1f) return@onDrawWithContent drawContent()
        val radius = reach * t
        if (ripple != null) {
            val spread = 22.dp.toPx() * (1f - (1f - t) * (1f - t))
            drawCircle(ripple, radius + spread, origin, alpha = .12f * (1f - t))
            drawCircle(ripple, radius + spread, origin, alpha = .65f * (1f - t), style = rim)
            drawCircle(ripple, radius + spread * 1.65f, origin, alpha = .32f * (1f - t), style = echo)
        }
        path.reset()
        path.addOval(Rect(origin, radius))
        clipPath(path) { this@onDrawWithContent.drawContent() }
    }
}
