package com.example.quran.core.design.scene.stillwater

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import com.example.quran.core.design.motion.canvas.Atmosphere
import com.example.quran.core.design.motion.canvas.cacheStrip
import com.example.quran.core.design.motion.canvas.CanvasStrip
import kotlin.math.sin
import com.example.quran.core.design.motion.canvas.LakeSurface
import com.example.quran.core.design.motion.canvas.Parallax
import com.example.quran.core.design.motion.canvas.WaterRipples

/** The same shoreline under the real sky and the interactive study. Null light position means no reflection. */
internal class LakeLandscape(size: Size, private val quiet: Boolean) {
    private val w = size.width
    private val h = size.height
    private val unit = size.minDimension / 400f
    private val horizon = h * HORIZON
    private val shower by lazy { Atmosphere(2425L, 146) }
    private val lake = LakeSurface(4207L)
    private val terrain = Terrain(size, horizon)
    private val meadow = Meadow(w, h)

    private var reflectionLight: Light? = null
    private var reflectionX: Float? = null
    private var reflections: Highlights? = null
    private var stableFrames = 0

    fun draw(
        scope: DrawScope, light: Light, camera: Parallax, time: Float, windTime: Float,
        lightX: Float?, intensity: Float, rain: Float = 0f, ripples: WaterRipples? = null,
    ) = with(scope) {
        basin(this, light, camera, lightX, intensity)
        if (reflectionLight !== light || lightX != reflectionX) {
            reflectionLight = light
            reflectionX = lightX
            reflections = null
            stableFrames = 0
        }
        if (stableFrames < 4) {
            stableFrames++
            glints(this, light, lightX, intensity, time)
        } else {
            val marks = reflections ?: Highlights(
                cacheStrip(HORIZON, .91f) { glints(this, light, lightX, intensity * .7f, time) },
                cacheStrip(HORIZON, .91f) { glints(this, light, lightX, intensity * .46f, time + 2.3f) },
            ).also { reflections = it }
            marks.draw(this, time)
        }
        clipRect(top = horizon) {
            ripples?.draw(this, horizon, time, light.sun)
        }
        if (rain > 0f) shower.shower(this, horizon, time, light.cloud.copy(alpha = .72f * rain), camera.position)
        foreground(this, light, camera, windTime, rain)
    }

    fun basin(scope: DrawScope, light: Light, camera: Parallax, lightX: Float?, intensity: Float) = with(scope) {
        // Lower the skyline and its reflection together to leave open sky between the date and peaks.
        if (quiet) with(terrain) { terrain(light, camera, ridgeScale = .66f) } else terrain.draw(this, light, camera)
        clipRect(top = horizon) {
            if (lightX != null) {
                val at = Offset(lightX, horizon)
                val colors = listOf(light.glow.copy(alpha = .44f * intensity), light.glow.copy(alpha = 0f))
                drawCircle(Brush.radialGradient(colors, at, 108 * unit), 108 * unit, at)
            }
        }
    }

    fun glints(scope: DrawScope, light: Light, lightX: Float?, intensity: Float, time: Float) = with(scope) {
        clipRect(top = horizon) {
            val reflection = light.sun.copy(alpha = if (lightX == null) 0f else intensity)
            lake.draw(this, horizon, lightX ?: 0f, time, reflection, light.cloud.copy(alpha = .22f))
        }
    }

    fun foreground(scope: DrawScope, light: Light, camera: Parallax, windTime: Float, rain: Float) = with(scope) {
        terrain.banks(this, light, camera, windTime, rain)
        meadow.draw(this, light, windTime, camera, rain, quiet = quiet)
    }
}

/** The two layers of broken light travel at different speeds across the water. */
internal class Highlights(private val sheen: CanvasStrip, private val glints: CanvasStrip) {
    fun draw(scope: DrawScope, seconds: Float) {
        val travel = scope.size.minDimension * .009f
        sheen.draw(scope, travel * sin(seconds * .81f))
        glints.draw(scope, travel * sin(seconds * 1.3f + 2f))
    }
}
