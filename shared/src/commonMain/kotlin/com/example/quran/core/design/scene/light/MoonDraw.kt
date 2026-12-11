package com.example.quran.core.design.scene.light

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.quran.core.calendar.MoonShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val MOON_STEPS = 40

/**
 * The moon as a lit shape on a faint face, [opacity] of it showing (the moon fades as it rises and sets). The lit side is bounded by the limb (a half circle) and the terminator (half an
 * ellipse as wide as the phase says): the terminator is on the lit side for a crescent and on the dark side for a gibbous moon. A waxing moon is lit on the right, a waning one on the left,
 * as it is seen from the north.
 */
internal fun DrawScope.drawMoon(center: Offset, radius: Float, color: Color, moon: MoonShape, opacity: Float = 1f) {
    drawCircle(color.copy(alpha = 0.14f * opacity), radius, center)
    if (moon.lit <= 0.005f) return
    if (moon.lit >= 0.995f) {
        drawCircle(color.copy(alpha = opacity), radius, center)
        return
    }
    val side = if (moon.waxing) 1f else -1f
    // The terminator's reach across the face: 1 for a new moon, 0 for a half moon, -1 for a full one.
    val terminator = 1f - 2f * moon.lit
    val path = Path().apply {
        for (step in 0..MOON_STEPS) {
            val angle = -PI / 2 + PI * step / MOON_STEPS
            val point = Offset(center.x + side * radius * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat())
            if (step == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
        }
        for (step in MOON_STEPS downTo 0) {
            val angle = -PI / 2 + PI * step / MOON_STEPS
            lineTo(center.x + side * radius * terminator * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat())
        }
        close()
    }
    drawPath(path, color.copy(alpha = opacity))
}
