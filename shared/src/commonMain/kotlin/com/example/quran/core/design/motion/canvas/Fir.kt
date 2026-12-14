package com.example.quran.core.design.motion.canvas

import androidx.compose.ui.graphics.Path
import com.example.quran.core.design.scene.Lcg

/** Seeded fir silhouette for a wooded shoreline, with fewer branches on distant trees. */
internal fun Path.fir(rng: Lcg, x: Float, base: Float, height: Float) {
    val width = height * rng.between(.11f, .20f)
    val top = base - height
    moveTo(x, top)
    val step = if (height < 16f) 3 else 1
    for (i in 1..13 step step) {
        val k = i / 14f
        val v = top + k * height
        val span = width * k * rng.between(.78f,1.22f)
        lineTo(x + span, v)
        lineTo(x + span * .37f, v - height * .028f)
    }
    lineTo(x + .012f * height, base)
    lineTo(x - .012f * height, base)
    for (i in 13 downTo 1 step step) {
        val k = i / 14f
        val v = top + k * height
        val span = width * k * rng.between(.78f,1.22f)
        lineTo(x - span * .37f, v - height * .028f)
        lineTo(x - span, v)
    }
    close()
}
