package com.example.quran.core.design.backdrop

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import com.example.quran.core.design.motion.canvas.fir
import com.example.quran.core.design.motion.canvas.Lcg
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.sin

/** A print on the reader's paper. The central valley stays open, with movement only at the two edges. */
@Composable
internal fun StillwaterBackdrop(animate: Boolean, modifier: Modifier) {
    val clock = rememberSceneSeconds(animate)
    val colors = QuranTheme.colors
    Spacer(modifier.fillMaxSize().drawWithCache {
        val w = size.width
        val h = size.height
        val water = h * .81f
        val rise = minOf(w * .32f, h * .26f)
        val seed = Lcg(2401L)
        fun shore(heights: List<Float>, wooded: Boolean) = Path().apply {
            moveTo(0f, water)
            for (i in 0..96) {
                val x = i / 96f
                val j = (x * heights.lastIndex).toInt().coerceAtMost(heights.lastIndex - 1)
                val height = heights[j] + (heights[j + 1] - heights[j]) * (x * heights.lastIndex - j)
                val y = water - rise * height * seed.between(.96f, 1.04f)
                lineTo(w * x, y)
            }
            lineTo(w, water)
            close()
            if (wooded) {
                repeat(22) { i ->
                    val side = i % 2 == 0
                    val edge = seed.between(0f, .18f)
                    fir(seed, w * (if (side) edge else 1f - edge), water, rise * (.88f - edge * 3f) * seed.between(.55f, 1f))
                }
            }
        }
        val range = shore(listOf(.94f, .66f, .74f, .48f, .31f, .40f, .26f, .46f, .59f, .48f, .86f, .7f), false)
        val bank = shore(listOf(.35f, .18f, .05f, 0f, 0f, .08f, .24f, .44f), true)
        val ink = colors.accent
        val mist = Brush.horizontalGradient(listOf(ink.copy(.34f), ink.copy(.045f), ink.copy(.34f)))
        val foreground = Brush.horizontalGradient(listOf(ink.copy(.55f), ink.copy(.08f), ink.copy(.55f)))
        onDrawBehind {
            drawPath(range, mist)
            drawPath(bank, foreground)
            scale(1f, -.55f, Offset(w / 2f, water)) {
                drawPath(range, mist, alpha = .42f)
                drawPath(bank, foreground, alpha = .52f)
            }
            val t = clock.floatValue
            repeat(16) { i ->
                val wave = sin(t * .58f + i * 1.72f)
                val fromEdge = (i * 7 % 13 + 1) * .014f
                val x = w * if (i % 2 == 0) fromEdge else 1f - fromEdge
                val y = water + rise * (i + 1) * .022f
                val span = rise * (.065f + wave * .025f)
                drawLine(colors.ornament, Offset(x - span, y), Offset(x + span, y),
                    strokeWidth = rise * .010f, alpha = .46f + wave * .18f)
            }
        }
    })
}
