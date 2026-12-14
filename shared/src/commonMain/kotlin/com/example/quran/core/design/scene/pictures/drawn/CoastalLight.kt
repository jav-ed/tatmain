package com.example.quran.core.design.scene.pictures.drawn

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed
import kotlin.math.sin

private val mainsail = Path().apply {
    moveTo(-.5f, -21f)
    quadraticTo(-2f, -14f, -10f, -5f)
    quadraticTo(-5f, -6.5f, -.5f, -4f)
    close()
}
private val jib = Path().apply {
    moveTo(.6f, -17f)
    quadraticTo(1f, -13f, 7f, -5f)
    lineTo(.6f, -4f)
    close()
}
private val hull = Path().apply {
    moveTo(-11f, -3.4f)
    quadraticTo(0f, -1.6f, 10f, -3.8f)
    lineTo(6f, 0f)
    lineTo(-7f, 0f)
    close()
}

/** One sail beyond the quay. A broken image below it catches the same wind. */
internal fun DrawScope.drawSailboat(tone: SkyTone, y: Float, seconds: Float) {
    val canvas = mixed(tone.horizon, tone.body, .53f)
    val wood = mixed(tone.nearLand, Color.Black, .45f)
    val sway = sin(seconds * .92f)
    translate(135f + .94f * sway, y + 15f + .36f * sin(seconds * 1.48f)) {
        drawLine(wood, Offset(0f, -22f), Offset(0f, -2f), .46f)
        drawPath(mainsail, Brush.horizontalGradient(listOf(canvas, mixed(canvas, wood, .43f)), -10f, 0f))
        drawPath(jib, canvas, alpha = .84f)
        drawPath(hull, wood)
        drawLine(tone.body, Offset(-13f, .4f), Offset(10f, .4f), .54f, alpha = .8f)
        for (i in 1..11) {
            val r = 9f - .73f * i
            val x = sin(i * 1.3f + seconds) * 1.76f
            val down = i * 1.38f
            drawLine(if (i < 3) wood else canvas, Offset(x - r, down), Offset(x + .72f * r, down), .68f,
                alpha = (1f - i / 12f) * .68f)
        }
    }
}
