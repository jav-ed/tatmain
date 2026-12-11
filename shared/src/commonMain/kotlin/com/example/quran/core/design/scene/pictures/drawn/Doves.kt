package com.example.quran.core.design.scene.pictures.drawn

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

/**
 * The doves that circle the minaret by day while a drawn place answers the call, in units of the sheet: [circle] is [cx, cy, rx, ry] from the drawing, [seconds] the clock of the scene (0 where
 * animations are removed: the doves then stand still on their circle). Each is a short arc of two wings that beat, in the dark of the near land, as strong as the light of the day allows.
 */
internal fun DrawScope.drawDoves(circle: List<Float>, seconds: Float, color: Color, day: Float) {
    val (cx, cy, rx, ry) = circle
    val ink = color.copy(alpha = DOVE_ALPHA * day)
    val stroke = Stroke(width = WING_STROKE)
    repeat(DOVES) { index ->
        val angle = seconds * TURN_PER_SECOND + index * SPACING
        val x = cx + rx * cos(angle)
        val y = cy + ry * sin(angle)
        // The wings rise and fall; each dove beats a little out of step with the others.
        val beat = WING_LIFT * (0.6f + 0.4f * sin(seconds * BEATS_PER_SECOND + index * 1.7f))
        val wings = Path().apply {
            moveTo(x - WING_SPAN, y - beat * 0.6f)
            quadraticTo(x - WING_SPAN / 2, y - beat, x, y)
            quadraticTo(x + WING_SPAN / 2, y - beat, x + WING_SPAN, y - beat * 0.6f)
        }
        drawPath(wings, ink, style = stroke)
    }
}

private const val DOVES = 5
private const val SPACING = 1.25f
private const val TURN_PER_SECOND = 0.35f
private const val BEATS_PER_SECOND = 7f
private const val WING_SPAN = 1.75f
private const val WING_LIFT = 1.5f
private const val WING_STROKE = 0.48f
private const val DOVE_ALPHA = 0.75f
