package com.example.quran.core.design.scene.stillwater

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import com.example.quran.core.design.motion.canvas.*
import com.example.quran.core.design.scene.Lcg
import kotlin.math.*

internal const val HORIZON = .57f
internal const val LIGHT_X = .58f

internal class Stillwater(size: Size) {
    private val w = size.width
    private val h = size.height
    private val unit = size.minDimension / 400f
    private val horizon = h * HORIZON
    private val stars = Atmosphere(678L, 140)
    private val lake = LakeLandscape(size, quiet = false)
    private val bird = Path()
    private val crescent = Path()
    private val extraStars = Atmosphere(98485L, 350)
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

    private var skyLight: Light? = null
    private var skyPan = 0f
    private var settled = 0
    private var skyImage: CanvasStrip? = null

    private fun DrawScope.lightAndStars(light: Light, time: Float, camera: Parallax, reveal: Float, trail: Float) {
        val x = LIGHT_X*w + camera.shift(5f)
        val y = h*(.329f - .105f*light.day - .075f*light.night)
        drawRect(Brush.verticalGradient(0f to light.zenith,.29f to light.sky,.61f to light.haze,
            .94f to light.rim, 1f to light.rim, endY=horizon), size=Size(w,horizon))
        stars.stars(this, h*.44f, time, Color.White.copy(alpha=max(reveal,.22f*(1-light.day)+light.night*.78f)))
        if (reveal > .01f) {
            drawRect(Brush.verticalGradient(0f to light.zenith.copy(alpha=reveal*.4f),1f to light.zenith.copy(alpha=0f),endY=horizon))
            extraStars.stars(this, h*.49f, time, light.sun.copy(alpha=reveal))
            shootingStar(Offset(.93f*w,.098f*h),Offset(.32f*w,.31f*h),trail,Color.White)
            shootingStar(Offset(.59f*w,.14f*h),Offset(.18f*w,.277f*h),trail-.38f,light.sun)
        }
        val at = Offset(x,y)
        val radius = (30 - 5 * light.night) * unit
        drawCircle(Brush.radialGradient(0f to light.halo.copy(alpha=.74f),.31f to light.halo.copy(alpha=.31f),
            1f to light.halo.copy(alpha=0f),center=at,radius=radius*4.4f),radius*4.4f,at)
        drawCircle(light.sun.copy(alpha=.09f), radius*1.35f, at)
        drawCircle(light.sun.copy(alpha=.15f), radius*1.11f, at)
        if (light.night == 0f) {
            drawCircle(light.sun,radius,at)
        } else {
            val mask = at + Offset(.38f,-.27f) * radius
            crescent.rewind()
            crescent.addOval(androidx.compose.ui.geometry.Rect(mask,radius*.97f*light.night))
            clipPath(crescent, ClipOp.Difference) { drawCircle(light.sun,radius,at) }
        }
    }

    private fun DrawScope.sky(light: Light, time: Float, camera: Parallax, rain: Float, reveal: Float, trail: Float) {
        if (skyLight !== light || camera.position != skyPan) {
            skyLight = light
            skyPan = camera.position
            settled = 0
            skyImage = null
        }
        if (reveal > 0f || settled < 2) {
            if (settled < 2) settled++
            lightAndStars(light, time, camera, reveal, trail)
        } else {
            val sky = skyImage ?: cacheStrip(0f, HORIZON) {
                lightAndStars(light, time, camera, 0f, 0f)
            }.also { skyImage = it }
            sky.draw(this)
        }
        clouds(light, rain, camera, time)
        if (light.night == 1f) return
        bird.rewind()
        val flock = ((time*.032f + .35f) % 1f) * (w+150*unit) - 74*unit
        repeat(5) { i ->
            val t = time * 5 + i * 1.4f
            val flap = 2.4f + 2.5f * sin(t)
            val dx = (i-2) * 13f * unit
            val dy = (abs(i-2) * 5f + 4f * sin(t*.17f) + i%2*4) * unit
            val cx = flock + dx + camera.shift(14f)
            val cy = h * .274f + dy
            val span = unit * (.72f + i % 3 * .15f)
            val tip = flap * span
            bird.moveTo(cx - 6f * span, cy - tip)
            bird.quadraticTo(cx - 2.2f * span, cy - tip * .78f, cx, cy)
            bird.quadraticTo(cx + 2.2f * span, cy - tip * .85f, cx + 5.8f * span, cy - tip)
        }
        drawPath(bird, light.near, .92f * (1 - light.night), style = Stroke(unit, cap = StrokeCap.Round))
    }

    fun paint(
        scope: DrawScope, light: Light, time: Float, pan: Float, rain: Float, reveal: Float,
        ripples: WaterRipples, trail: Float,
    ) = with(scope) {
        val camera = Parallax(pan, unit)
        sky(light,time,camera,rain,reveal,trail)
        lake.draw(this, light, camera, time, time, LIGHT_X*w + camera.shift(5f), 1f, rain, ripples)
    }
}
