package com.example.quran.core.design.scene.stillwater

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import com.example.quran.core.design.motion.canvas.*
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
    private val crescent = Path()
    private val extraStars = Atmosphere(98485L, 350)
    private val skyLife = SkyLife(size)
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
        skyLife.draw(this, light, time, camera, rain, flight = .274f)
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
