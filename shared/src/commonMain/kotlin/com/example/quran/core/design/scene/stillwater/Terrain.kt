package com.example.quran.core.design.scene.stillwater

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.example.quran.core.design.motion.canvas.CanvasStrip
import com.example.quran.core.design.motion.canvas.Parallax
import com.example.quran.core.design.motion.canvas.breeze
import com.example.quran.core.design.motion.canvas.cacheStrip

/** Keep the ridges and foreground independent. Panning displaces them by different amounts. */
internal class Terrain(private val size: Size, private val horizon: Float) {
    private val hills = Hills(size.width, size.height, horizon)
    private var lightKey: Light? = null
    private var panKey = 0f
    private var stableFrames = 0
    private var ranges: CanvasStrip? = null
    private var trees: CanvasStrip? = null

    fun draw(scope: DrawScope, light: Light, camera: Parallax) = with(scope) {
        if (lightKey !== light || panKey != camera.position) {
            lightKey = light
            panKey = camera.position
            stableFrames = 0
            ranges = null
            trees = null
        }
        if (stableFrames < 2) {
            stableFrames++
            terrain(light, camera)
        } else {
            val strip = ranges ?: cacheStrip(.25f) { terrain(light, camera) }.also { ranges = it }
            strip.draw(this)
        }
    }

    fun DrawScope.terrain(light: Light, camera: Parallax, ridgeScale: Float = 1f) {
        drawRect(Brush.verticalGradient(0f to light.rim,.17f to light.water,.72f to light.deep,1f to light.ink,
            startY=horizon,endY=size.height),Offset(0f,horizon),Size(size.width,size.height-horizon))
        scale(1f, ridgeScale, Offset(0f, horizon)) { hills.ranges(this, light, camera) }
    }

    fun banks(scope: DrawScope, light: Light, camera: Parallax, time: Float, rain: Float) = with(scope) {
        // The Home host already records its own foreground. Only the interactive camera uses this cache.
        if (ranges == null) {
            hills.banks(this, light, camera, time, rain)
        } else {
            val strip = trees ?: cacheStrip(.30f) { hills.banks(this, light, camera, 0f, 0f) }.also { trees = it }
            val angle = (.43f + rain * .64f) * breeze(time, .5f)
            rotate(angle, Offset(size.width * .5f, size.height * .76f)) { strip.draw(this) }
        }
    }
}
