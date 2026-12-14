package com.example.quran.core.design.scene.stillwater

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import com.example.quran.core.design.motion.canvas.*
import com.example.quran.core.design.scene.Lcg
import kotlin.math.*

/** The same bank of wisps and small flock drift over Home and Explore. */
internal class SkyLife(size: Size) {
    private val w = size.width
    private val h = size.height
    private val unit = size.minDimension / 400f
    private val bird = Path()
    private val rng = Lcg(93L)
    private val wisps = List(15) { i ->
        val width = rng.between(62f,205f)
        val height = rng.between(2f,9f)
        val y = if (i%2 == 0) rng.between(.21f,.31f) else rng.between(.32f,.423f)
        val outline = Path().apply {
            moveTo(0f,0f)
            for (j in 1..16) {
                val k = j / 16f
                val rise = sin(PI.toFloat() * k) * height * rng.between(.44f,1.3f)
                quadraticTo(width * (k-.03f), -rise * 1.36f, width*k, -rise)
            }
            cubicTo(width*.78f,height*.24f, width*.19f,height*.71f, 0f,0f)
        }
        Wisp(outline, rng.next(), y, rng.between(.25f,.82f), width)
    }

    private class Wisp(val path: Path, val x: Float, val y: Float, val speed: Float, val width: Float) {
        var image: ImageBitmap? = null
    }

    private var cloudLight: Light? = null
    private var stableFrames = 0

    private fun DrawScope.clouds(light: Light, rain: Float, camera: Parallax, time: Float) {
        if (cloudLight !== light) {
            cloudLight = light
            stableFrames = 0
        }
        if (stableFrames < 3) stableFrames++
        for (c in wisps) {
            val width = unit * c.width
            val span = w + width + unit * 2
            val left = ((c.x * span + time * unit * c.speed * 3 + camera.shift(110f) + span) % span) - width
            val top = c.y * h
            if (stableFrames == 1) {
                translate(left, top) { paintWisp(c, light, rain) }
                continue
            }
            // The camera only translates each wisp. Cache its own small bounds, never a screen of sky.
            if (stableFrames == 2) {
                val tile = c.image ?: ImageBitmap(ceil(width).toInt(), ceil(27f * unit).toInt()).also { c.image = it }
                CanvasDrawScope().draw(this, layoutDirection, Canvas(tile), size) {
                    drawRect(Color.Transparent, blendMode = BlendMode.Clear)
                    translate(top = 20f * unit) { paintWisp(c, light, rain) }
                }
                tile.prepareToDraw()
            }
            drawImage(checkNotNull(c.image), Offset(left, top - 20f * unit))
        }
    }

    private fun DrawScope.paintWisp(c: Wisp, light: Light, rain: Float) {
        scale(unit, unit, Offset.Zero) {
            drawPath(c.path, light.cloud, alpha = .16f + .46f * c.speed)
            translate(top = -1.6f) { drawPath(c.path, light.sky, alpha = .18f + .5f * rain) }
        }
    }

    fun draw(
        scope: DrawScope, light: Light, time: Float, camera: Parallax, rain: Float,
        flight: Float, cloudShift: Float = 0f, birds: Boolean = true,
    ) = with(scope) {
        translate(top = cloudShift * h) { clouds(light, rain, camera, time) }
        if (light.night == 1f || !birds) return@with
        bird.rewind()
        val flock = ((time*.027f + .375f) % 1f) * (w+150*unit) - 74*unit
        repeat(5) { i ->
            val t = time * 5 + i * 1.4f
            val flap = 2.15f + 3.25f * sin(t)
            val dx = (i-2) * 13f * unit
            val dy = (abs(i-2) * 5f + 4f * sin(t*.17f) + i%2*4) * unit
            val cx = flock + dx + camera.shift(14f)
            val cy = h * flight + dy
            val span = unit * (.87f + i % 3 * .17f)
            val tip = flap * span
            bird.moveTo(cx - 6f * span, cy - tip)
            bird.quadraticTo(cx - 2.2f * span, cy - tip * .78f, cx, cy)
            bird.quadraticTo(cx + 2.2f * span, cy - tip * .85f, cx + 5.8f * span, cy - tip)
        }
        drawPath(bird, light.near, .92f * (1 - light.night), style = Stroke(1.32f * unit, cap = StrokeCap.Round))
    }

}
