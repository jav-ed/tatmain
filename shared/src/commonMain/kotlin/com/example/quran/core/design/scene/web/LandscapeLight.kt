package com.example.quran.core.design.scene.web

import com.example.quran.core.design.scene.web.flag.AqsaFlag
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.canvas.rememberFrameSeconds
import com.example.quran.core.design.scene.web.Dusk
import com.example.quran.core.design.scene.web.flag.FlagLayout
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Native studies of Tatmain Web's skies. Only the overlay reads time. The WebP stays in its own layer. */
@Composable
internal fun LandscapeLight(id: String, moving: Boolean, flag: FlagLayout = FlagLayout.Full) {
    val clock = rememberFrameSeconds(moving && !LocalSystemReducesMotion.current, preservePhase = true, settleWhenIdle = true)
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val w = size.width
        val h = size.height
        val ink = when (id) {
            "background:fjord" -> Color(0xff6bf7ca)
            "background:sahel" -> Color(0xffc7afff)
            "background:java" -> Color(0xffe1fa8f)
            else -> Dusk.gold
        }
        val glow = Brush.radialGradient(listOf(ink, Color.Transparent), center = Offset.Zero, radius = w * .52f)
        val cloth = if (id.startsWith("background:aqsa")) AqsaFlag(flag) else null
        val aurora = Brush.verticalGradient(listOf(Color.Transparent, ink.copy(alpha = .46f), Color.Transparent), -.22f * h, .025f * h)
        val bright = Dusk.ink
        val dot = .9.dp.toPx()
        onDrawBehind {
            val t = clock.floatValue
            when (id) {
                "background:fjord" -> {
                    // A folded ribbon. Tilt neighbouring shafts together so the crest travels along the sky.
                    val step = w / 128f
                    repeat(128) { i ->
                        val u = i / 128f
                        val y = h * (.31f + .055f * sin(7f*u + .24f*t) + .014f * cos(13f*u - .41f*t))
                        val density = .84f*sin(PI.toFloat()*u) * (.58f + .18f * sin(i*.9f+t*.5f) + .21f*cos(17f*u-t*.24f))
                        translate(i*step, y) {
                            drawLine(aurora, Offset(-.044f*w, -.22f*h), Offset(0f, .025f*h), step*1.8f, alpha = density)
                        }
                    }
                }
                "background:aqsa", "background:aqsa-blue" -> checkNotNull(cloth).draw(this, t, id == "background:aqsa-blue")
                "background:makkah" -> repeat(108) { i ->
                    val pt = Offset(w * ((i*.618f + t*.025f) % 1f), h * ((i*.357f + t*(.43f + i%3*.08f)) % 1f))
                    drawLine(bright, pt, pt + Offset(dot, dot * (5 + i%7)), dot*.7f, alpha = .10f + i%3*.045f)
                }
                "background:andalusia", "background:java" -> repeat(24) { i ->
                    val blossom = id == "background:andalusia"
                    val rise = if (blossom) ((i*.245f+t*.035f)%1f)*.8f else .74f+.12f*sin(i*1.7f+t*.23f)
                    val pt = Offset(w*((i*.618f)%1f + .042f*sin(i+t*.48f)), h*rise)
                    val alpha = .42f + .36f*sin(1.7f*i+t)
                    if (blossom) drawOval(bright, pt, Size(dot*4, dot*(1.8f + sin(i+t))), alpha)
                    else {
                        drawCircle(ink, dot*4f, pt, alpha*.17f)
                        drawCircle(ink, dot*1.4f, pt, alpha)
                    }
                }
                "background:sahel", "background:madinah" -> {
                    // A slow change of light over the horizon, never a full-screen flash.
                    val storm = id == "background:sahel"
                    translate(w * (if (storm) .28f else .72f), h*.67f) {
                        drawCircle(glow, w*.52f, Offset.Zero, alpha = .20f + .12f*sin(t * if (storm) .83f else .18f))
                    }
                }
                "background:dusk" -> {
                    val u = (t + .6f) % 13f / 2.6f
                    if (u < 1f) {
                        val head = Offset(w*(.87f-.48f*u), h*(.09f+.16f*u))
                        repeat(20) { i ->
                            val d = Offset(w*.006f, -h*.002f)
                            drawLine(bright, head + d*i.toFloat(), head + d*(i+1f), dot,
                                alpha = (1f-i/20f)*sin(PI.toFloat()*u))
                        }
                    }
                }
            }
            if (id == "background:dusk" || id == "background:fjord" || id == "background:aqsa-blue") {
                repeat(56) { i ->
                    drawCircle(bright, dot*(.45f + .23f*(i%4)), Offset(w*(i*.618034f%1f), h*.42f*(i*.4131f%1f)),
                        alpha = .45f + .37f*sin(i*1.45f + t*(.6f+i%3*.18f)))
                }
            }
        }
    })
}
