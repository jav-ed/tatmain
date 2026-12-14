package com.example.quran.core.design.scene.light

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.quran.core.design.motion.canvas.LightMarks
import com.example.quran.core.design.scene.Lcg
import kotlin.math.sin

/** Starlight arcs through the night behind the real lunar phase. Leave the date clear. */
@Composable
internal fun StarDust(clearance: Float) {
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val marks = LightMarks()
        val w = size.width
        val h = size.height
        val unit = size.minDimension / 380f
        val colors = listOf(Color(0x359a9cdb), Color(0x1420c5d5), Color.Transparent)
        onDrawBehind {
            if (clearance < .56f) {
                val random = Lcg(2048L)
                repeat(9) { i ->
                    val t = i * .125f
                    val at = Offset(w * t, h * (.29f + .24f * t + .04f * sin(t * 5)))
                    val fade = ((at.y / h - clearance) * 9f).coerceIn(0f, 1f)
                    val radius = size.minDimension * (.25f + random.next() * .28f)
                    drawCircle(Brush.radialGradient(colors, at, radius), radius, at, alpha = .39f * fade)
                }
                repeat(720) {
                    val t = random.next()
                    val offset = (random.next() + random.next() + random.next() - 1.5f) * .118f
                    val y = h * (.29f + .24f * t + .04f * sin(t * 5) + offset)
                    val fade = ((y / h - clearance) * 14f).coerceIn(0f, 1f)
                    marks.line(w * t, y, .025f * unit, random.between(.15f, .84f) * fade, random.next() > .9f)
                }
                marks.flush(this, Color(0xffdaf3ff), .61f * unit, 1.58f * unit)
            }
        }
    })
}
