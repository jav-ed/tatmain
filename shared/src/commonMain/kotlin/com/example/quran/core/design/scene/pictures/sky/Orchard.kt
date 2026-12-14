package com.example.quran.core.design.scene.pictures.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.quran.core.design.scene.Lcg
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed
import kotlin.math.sin

/** Hand-placed cypresses on a terrace. All coordinates use the 180-unit illustration sheet. */
private fun Path.cypress(x: Float, y: Float, h: Float, rng: Lcg) {
    val r = h * .084f
    moveTo(x, y - h)
    for (i in 1..22) {
        val t = i / 23f
        val spread = r * sin(t * 2.67f) * rng.between(.78f, 1.18f)
        lineTo(x + spread, y - h + t * h * .91f)
    }
    lineTo(x + .35f, y - h * .08f)
    lineTo(x + .35f, y)
    lineTo(x - .35f, y)
    lineTo(x - .35f, y - h * .08f)
    for (i in 22 downTo 1) {
        val t = i / 23f
        val spread = r * sin(t * 2.67f) * rng.between(.78f, 1.18f)
        lineTo(x - spread, y - h + t * h * .91f)
    }
    close()
}

internal class Orchard(private val olive: Boolean) {
    private val farTrees = Path()
    private val blades = Path()
    private val seeds = Path()
    private val terraces = Path()

    init {
        val rng = Lcg(if (olive) 231L else 619L)
        val grove = if (olive) listOf(14f, 18f, 21f, 39f, 55f, 58f, 62f, 73f)
            else listOf(106f, 110f, 112f, 125f, 131f, 150f, 153f, 166f, 171f)
        for (x in grove) {
            val y = if (olive) 292f - x * .10f else 260f - (x - 110f) * .15f
            farTrees.cypress(x, y, rng.between(9f, 30f), rng)
        }
        for (i in 0..6) {
            val y = if (olive) 286f else 268f
            val spread = 3.2f * i
            terraces.moveTo(-2f, y + spread)
            terraces.cubicTo(53f, y - 17f + spread, 92f, y + 24f + spread, 182f, y - 4f + spread)
        }
        repeat(420) {
            val x = rng.between(0f, 180f)
            val root = rng.between(if (olive) 299f else 283f, 332f)
            val len = rng.between(1.1f, 6.7f) * (1f + .56f * sin(.14f * x))
            val bend = rng.between(-.5f, 1.9f)
            blades.moveTo(x, root)
            blades.quadraticTo(x, root - len * .6f, x + bend, root - len)
            blades.lineTo(x + .55f, root)
            blades.close()
            if (rng.next() < .26f) seeds.addOval(Rect(Offset(x + bend, root - len), rng.between(.31f, .73f)))
        }
    }

    fun distant(scope: DrawScope, tone: SkyTone) = with(scope) {
        val ink = mixed(tone.nearLand, tone.shade(Color(0xff183c39)), .67f)
        drawPath(farTrees, ink, .76f)
        drawPath(terraces, tone.horizon, .26f, style = Stroke(.67f))
    }

    fun grasses(scope: DrawScope, tone: SkyTone) = with(scope) {
        drawPath(blades, Brush.verticalGradient(listOf(tone.horizon, tone.nearLand), 276f, 332f), .45f)
        drawPath(seeds, tone.body, .18f + .56f * tone.lit)
    }
}
