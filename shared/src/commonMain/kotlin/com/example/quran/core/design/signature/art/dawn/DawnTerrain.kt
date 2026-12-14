package com.example.quran.core.design.signature.art.dawn

import com.example.quran.core.design.signature.art.*

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*
import kotlin.random.Random


/** The original ridges and their reflections share one set of paths for the entire performance. */
internal class DawnTerrain {
    private val random = Random(72)
    private fun rand() = random.nextFloat()
    private class Ridge(val land: Path, val facets: Path, val rims: Path, val forest: Path)

    private fun ridge(values: IntArray, trees: Float = 0f, edge: Boolean = false): Ridge {
        val land = Path()
        val facets = Path()
        val rims = Path()
        land.moveTo(-50f, SHORE + 2)
        var old = p(-50, SHORE)
        for (i in 0..380) {
            val x = -35f + i * 470f / 380
            val at = i / 380f * (values.size - 1)
            val j = at.toInt().coerceAtMost(values.size - 2)
            val base = mix(values[j].toFloat(), values[j + 1].toFloat(), at - j)
            val y = base + sin(x * .425f) * 1.13f + sin(x * .172f + 1) * 1.3f + rand() * 2.2f
            val o = p(x, y)
            land.lineTo(o.x, o.y)
            val d = if (x < 200) 1f else -1f
            if (edge && (y - old.y) * d > 0 && y < 177) {
                val len = rand() * 14 + 3
                facets.moveTo(o.x, y)
                facets.lineTo(o.x + d * (len * .59f), y + len * 1.6f)
                facets.lineTo(o.x - d * 4f, y + 4)
                facets.close()
                rims.moveTo(o.x - 1.6f, y - 1.2f)
                rims.lineTo(o.x + d * 7, y + 6)
            }
            old = o
        }
        land.lineTo(460f, SHORE + 2)
        land.close()
        val treesPath = Path()
        if (trees > 0) {
            for (i in 0..410) {
                val x = i * 1.04f - 12f
                val at = (x + 35) / 470f * (values.size - 1)
                val j = at.toInt()
                val base = mix(values[j].toFloat(), values[j + 1].toFloat(), at - j)
                val y = base + rand() * 2
                val h = (.27f + .81f * rand()) * trees * (.12f + abs((x - 200) / 185f).pow(2))
                val tx = x
                treesPath.moveTo(tx - 1 - h * .16f, y + 5)
                treesPath.lineTo(tx, y - h)
                treesPath.lineTo(tx + 1 + h * .17f, y + 5)
                treesPath.close()
            }
        }
        return Ridge(land, facets, rims, treesPath)
    }

    private val summits = ridge(intArrayOf(115, 132, 110, 147, 157, 144, 177, 170, 181, 160, 169, 128, 112, 139, 112), edge = true)
    private val peaks = ridge(intArrayOf(157, 111, 135, 90, 116, 124, 152, 146, 166, 182, 193, 184, 158, 143, 148, 106, 94, 126, 112, 143, 151), edge = true)
    private val valley = ridge(intArrayOf(108, 150, 144, 156, 180, 185, 196, 205, 192, 186, 159, 153, 148, 118))
    private val woods = ridge(intArrayOf(146, 153, 151, 179, 187, 190, 210, 217, 208, 198, 182, 179, 147, 119, 124), trees = 12f)
    private val shore = ridge(intArrayOf(157, 154, 181, 182, 202, 209, 221, 225, 222, 215, 199, 192, 183, 143, 119), trees = 23f)
    private val lights = List(24) { Pair(p(rand() * 309 + 50, SHORE - rand() * 3), rand()) }

    fun draw(scope: DrawScope, t: Float, light: Float, reflected: Boolean) = with(scope) {
        val glide = ease(t, 0f, 6.45f) - .5f
        fun paint(ridge: Ridge, tone: Color, bottom: Color, dx: Float) {
            val forest = !ridge.forest.isEmpty
            val body = Brush.verticalGradient(listOf(tone, bottom), startY = if (forest) 157f else 120f, endY = SHORE)
            translate(left = dx * glide) {
                drawPath(ridge.land, body)
                if (!ridge.facets.isEmpty) clipPath(ridge.land) {
                    drawPath(ridge.facets, peach.a(.04f + .25f * light))
                    drawPath(ridge.rims, dawnWhite.a(.1f + .6f * light), style = Stroke(.88f))
                }
                if (forest) drawPath(ridge.forest, body)
            }
        }
        paint(summits, col(0x33315c, 0xdc7377, light), col(0x535481, 0xffcb96, light), 3f)
        paint(peaks, col(0x29284b, 0x854664, light), col(0x51527c, 0xf79c80, light), -6f)
        paint(valley, col(0x242242, 0x433456, light), col(0x3e456c, 0xcb7281, light), 9f)
        wash(apricot, .11f + .61f * light, 200f, 189f, 177f, .42f)
        paint(woods, col(0x161d3d, 0x26223e, light), col(0x2d3456, 0x90506c, light), -13f)
        wash(apricot, .03f + light * .43f, 200f, 217f, 155f, .078f)
        paint(shore, pine, col(0x1a2943, 0x473251, light), 20f)
        if (!reflected) {
            wash(peach, .09f + light * .54f, 200f, 225f, 155f, .022f)
            for ((point, strength) in lights) {
                val k = (1 - light) * strength
                drawCircle(apricot.a(k), .82f, point)
                wash(apricot, .46f * k, point.x, point.y, 4.4f)
            }
        }
    }
}
