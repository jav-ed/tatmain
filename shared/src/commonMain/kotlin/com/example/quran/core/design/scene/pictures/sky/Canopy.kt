package com.example.quran.core.design.scene.pictures.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import com.example.quran.core.design.motion.canvas.breeze
import com.example.quran.core.design.scene.Lcg
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A branch carries one uneven mass of leaves. Its highlights travel with its outline. */
internal class Canopy(seed: Long, private val x: Float, y: Float, width: Float, height: Float) {
    private val foliage = Path()
    private val sunlit = Path()
    private val phase = (seed % 31) * .19f
    private val top = y - height
    private val base = y + height

    init {
        val rng = Lcg(seed)
        fun edge(angle: Float, r: Float) = Offset(
            x + width * r * cos(angle),
            y + height * r * sin(angle) + height * .09f * sin(3 * angle + phase)
        )
        val first = edge(0f, .94f)
        foliage.moveTo(first.x, first.y)
        for (i in 1..44) {
            val a = (2 * PI * i / 44).toFloat()
            val extent = rng.between(.83f, 1.02f)
            val outside = edge(a - .074f, extent + rng.between(.04f, .23f))
            val end = if (i == 44) first else edge(a, extent)
            foliage.quadraticTo(outside.x, outside.y, end.x, end.y)
        }
        foliage.close()
        repeat(24) {
            val at = edge(rng.between(3.2f, 5.84f), rng.between(.36f, .9f))
            val reach = rng.between(.9f, 2.8f)
            sunlit.moveTo(at.x, at.y)
            sunlit.quadraticTo(at.x + .3f, at.y - 1.7f, at.x + reach, at.y - 1f)
            sunlit.quadraticTo(at.x + reach * .64f, at.y + .5f, at.x, at.y)
        }
    }

    fun paint(scope: DrawScope, tone: SkyTone, color: Color, time: Float, wind: Boolean) = with(scope) {
        val sway = if (wind) .85f * breeze(time, x / 180f, phase) else 0f
        val glow = mixed(color, tone.horizon, .14f)
        val shade = mixed(color, Color.Black, .26f)
        translate(sway, sway * .26f) {
            drawPath(foliage, Brush.verticalGradient(listOf(glow, color, shade), top, base))
            drawPath(sunlit, tone.body, alpha = .05f + tone.lit * .32f)
        }
    }
}
