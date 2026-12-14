package com.example.quran.core.design.scene.pictures.drawn

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed
import com.example.quran.core.scene.drawing.Drawing

/** The paving sits behind the arch openings. Their stone edges and lamp frames catch the light in front. */
internal class Arcade(private val drawing: Drawing) {
    private val width = drawing.width
    private val floor = drawing.layers.last { it.arches.isEmpty() }.ground.first()[1]
    private val joints = Path().apply {
        for (i in -7..7) {
            moveTo(width * .5f + i * 14f, floor)
            lineTo(width * .5f + i * 64f, floor + 150f)
        }
        for (i in 0..6) {
            val y = floor + i * (2f + i * 3f)
            moveTo(0f, y)
            lineTo(width, y)
        }
    }
    private val stone = Path().apply {
        for (layer in drawing.layers) for ((left, right, top, spring) in layer.arches) {
            val pull = top + (spring - top) * ARCH_PULL
            val x = (left + right) * .5f
            moveTo(left, GROUND_FOOT)
            lineTo(left, spring)
            quadraticTo(left, pull, x, top)
            quadraticTo(right, pull, right, spring)
            lineTo(right, GROUND_FOOT)
            for ((lampX, lampY, radius) in drawing.lamps) {
                if (lampX in left..right) {
                    moveTo(x, top)
                    lineTo(lampX, lampY - 2.45f * radius)
                }
            }
        }
    }
    private val brass = Color(0xffffce83)

    fun paving(scope: DrawScope, tone: SkyTone, dark: Float) = with(scope) {
        val end = floor + 86f
        val glaze = Brush.verticalGradient(listOf(tone.horizon, tone.nearLand.copy(alpha = 0f)), floor, end)
        drawRect(glaze, Offset(0f, floor), Size(width, end - floor), alpha = .37f)
        drawPath(joints, tone.nearLand, alpha = .25f, style = Stroke(.44f))
        val light = Brush.verticalGradient(listOf(brass.copy(alpha = .46f * dark), brass.copy(alpha = 0f)), floor, end)
        for ((x, _, r) in drawing.lamps) {
            drawOval(light, Offset(x - 5f * r, floor), Size(10f * r, end - floor))
        }
    }

    fun lanterns(scope: DrawScope, tone: SkyTone, dark: Float) = with(scope) {
        val trim = mixed(tone.horizon, brass, .35f)
        drawPath(stone, Color.Black, .26f, style = Stroke(3.2f))
        drawPath(stone, trim, .51f, style = Stroke(.66f))
        for ((x, y, r) in drawing.lamps) {
            drawCircle(trim, 2.45f * r, Offset(x, y), .68f, style = Stroke(.46f))
            drawCircle(brass, .62f * r, Offset(x, y + 3.5f * r))
            val center = Offset(x, y)
            val glow = Brush.radialGradient(listOf(brass.copy(alpha = .56f * dark), brass.copy(alpha = 0f)), center, 15f * r)
            drawCircle(glow, 15f * r, center)
        }
    }
}
