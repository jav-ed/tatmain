package com.example.quran.core.design.motion.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.quran.core.design.scene.Lcg
import kotlin.math.sin

/** A field of fixed positions with independent phase and depth, allocated once per scene. */
class Atmosphere(seed: Long, count: Int) {
    private class Particle(random: Lcg) {
        val x = random.next()
        val y = random.next()
        val depth = random.next()
        val speed = random.between(0.7f, 1.6f)
        val phase = random.between(0f, 6.2832f)
    }

    init {
        require(count > 0 && seed in 1L..2_147_483_646L) { "Invalid field, seed=$seed count=$count" }
    }

    private val dots = LightMarks()
    private val random = Lcg(seed)
    private val field = List(count) { Particle(random) }

    fun stars(scope: DrawScope, height: Float, seconds: Float, color: Color) = with(scope) {
        if (color.alpha == 0f) return@with
        val unit = size.minDimension / 400f
        for (p in field) {
            val shine = (0.72f + 0.28f * sin(seconds * p.speed + p.phase)) * (1f - p.y * 0.65f)
            val center = Offset(size.width * p.x, height * p.y)
            val radius = unit * (0.26f + 0.86f * p.depth * p.depth)
            dots.line(center.x, center.y, unit * .025f, shine, p.depth > .64f)
            if (p.depth > 0.955f) {
                val ink = color.copy(alpha = color.alpha * shine)
                drawCircle(ink.copy(alpha = 0.12f * ink.alpha), radius * 3.2f, center)
                drawLine(ink, center - Offset(0f, radius * 3), center + Offset(0f, radius * 3), unit * 0.42f)
                drawLine(ink, center - Offset(radius * 2, 0f), center + Offset(radius * 2, 0f), unit * 0.42f)
            }
        }
        dots.flush(this, color, unit * .76f, unit * 1.8f)
    }

    fun shower(scope: DrawScope, horizon: Float, seconds: Float, color: Color, wind: Float = 0f) = with(scope) {
        if (color.alpha == 0f) return@with
        val unit = size.minDimension / 400f
        for (p in field) {
            val cycle = (seconds * p.speed + p.y) % 1f
            val impact = horizon + (size.height - horizon) * p.depth
            val x = (p.x + 1f + 0.12f * wind) % 1f * size.width
            val ink = color.copy(alpha = color.alpha * (0.32f + 0.68f * p.depth))
            if (cycle < 0.74f) {
                val y = cycle / 0.74f * impact
                val slant = (0.17f + wind * 0.12f)
                val end = Offset(x + (impact - y) * slant, y)
                val length = (5f + p.depth * 10f) * unit
                drawLine(ink, end + Offset(slant * length, -length), end, unit * 0.72f, StrokeCap.Round)
            } else {
                drawRipple(Offset(x, impact), (cycle - 0.74f) / 0.26f, unit * (4f + 11f * p.depth), ink, rings = 1)
            }
        }
    }
}
