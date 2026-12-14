package com.example.quran.core.design.scene.stillwater

import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.quran.core.design.motion.canvas.Parallax
import com.example.quran.core.design.motion.canvas.LightMarks
import com.example.quran.core.design.scene.Lcg
import kotlin.math.cos
import kotlin.math.sin

/** Small lights over the two quiet coves. Even the brightest points stay above the prayer line. */
internal class LakeLights {
    private val light = LightMarks()
    private val rng = Lcg(954L)
    private val points = List(22) { i ->
        val x = rng.between(.11f, .34f)
        Triple(if (i % 2 == 0) x else 1f - x, rng.between(.635f, .776f), rng.next() * 6.28f)
    }

    fun draw(scope: DrawScope, sun: Light, seconds: Float, camera: Parallax) = with(scope) {
        val unit = size.minDimension / 400f
        for ((x, y, phase) in points) {
            val t = phase + seconds * .57f
            val px = x * size.width + camera.shift(42f) + unit * 10 * sin(t)
            val py = y * size.height + unit * 6 * cos(t * 1.15f)
            val a = (.48f + .38f * sin(t * 2.8f)) * (1f - sun.day)
            light.line(px, py, unit * .025f, a, false)
            light.line(px, py, unit * .025f, a, true)
        }
        light.flush(this, sun.glow, 8f * unit, 2.45f * unit, thinOpacity = .16f)
    }
}
