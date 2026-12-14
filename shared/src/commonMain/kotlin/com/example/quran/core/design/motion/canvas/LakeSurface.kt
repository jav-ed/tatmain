package com.example.quran.core.design.motion.canvas

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.quran.core.design.scene.Lcg
import kotlin.math.sin

/** Horizontal glints get wider nearer the viewer. Keep the random marks stable as the light moves. */
class LakeSurface(seed: Long) {
    private class Glint(random: Lcg) {
        val depth = random.next().let { it * it }
        val across = random.next()
        val width = random.between(0.1f, 1f)
        val phase = random.between(0f, 6.28f)
        val speed = random.between(0.6f, 2.4f)
    }

    init { require(seed in 1L..2_147_483_646L) { "Invalid glint seed $seed" } }
    private val ambient = LightMarks()
    private val sun = LightMarks()
    private val random = Lcg(seed)
    private val marks = List(270) { Glint(random) }

    fun draw(scope: DrawScope, horizon: Float, lightX: Float, seconds: Float, reflection: Color, sheen: Color, bottom: Float = scope.size.height) =
        with(scope) {
            val unit = size.minDimension / 400f
            marks.forEachIndexed { index, mark ->
                val d = mark.depth
                val wave = sin(seconds * mark.speed + mark.phase)
                val breadth = (0.25f + d) * unit
                val depth = horizon + d * (bottom - horizon)
                val dx = wave * 7 * breadth
                if (index < 172) {
                    val width = (5 + 64 * mark.width + 3 * wave) * breadth
                    ambient.line(size.width * mark.across + dx, depth, width * .5f, .68f + .32f * wave, d > .42f)
                } else if (reflection.alpha > 0f) {
                    // Neighboring crests share a swell. The broken column widens towards the eye.
                    val swell = sin(17f * d - seconds * 1.9f)
                    val width = (4 + 40 * mark.width) * (1f + .32f * wave) * unit
                    val x = lightX + (mark.across - .5f) * (15 + d * 87) * unit
                    val fade = (1 - d) * (.58f + .31f * wave + .19f * swell)
                    sun.line(x + dx + 5f * breadth * swell, depth, width * .5f, fade, d > .22f)
                }
            }
            ambient.flush(this, sheen, .42f * unit, .96f * unit)
            sun.flush(this, reflection, .85f * unit, 1.65f * unit)
        }
}
