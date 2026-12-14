package com.example.quran.core.design.signature.art.garden

import com.example.quran.core.design.signature.art.*

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*
import kotlin.random.Random

private data class Vine(val a: Offset, val b: Offset, val c: Offset, val d: Offset) {
    fun at(s: Float): Offset {
        val k = 1 - s
        return a * (k * k * k) + b * (3 * k * k * s) + c * (3 * k * s * s) + d * (s * s * s)
    }

    fun stroke(s: Float): Path {
        val x = a + (b - a) * s
        val y = b + (c - b) * s
        val z = x + (y - x) * s
        val end = at(s)
        return Path().apply {
            moveTo(a.x, a.y)
            cubicTo(x.x, x.y, z.x, z.y, end.x, end.y)
        }
    }
}

private fun DrawScope.vine(
    v: Vine,
    t: Float,
    begin: Float,
    duration: Float,
    width: Float,
    ink: Color = darkLeaf
) {
    val k = ease(t, begin, begin + duration)
    if (k <= 0) return
    val stem = v.stroke(k)
    drawPath(stem, ink, style = Stroke(width, cap = StrokeCap.Round))
    if (width > 1.3f) drawPath(stem, butter.a(.73f), style = Stroke(.53f))
    if (k < 1f) {
        val o = v.at(k)
        wash(saffron, .48f, o.x, o.y, 7f)
        drawCircle(saffron, 1.8f, o)
    }
}

private fun DrawScope.garland(t: Float) {
    val lower = Vine(p(201, 295), p(134, 294), p(67, 244), p(88, 166))
    val upper = Vine(p(88, 166), p(108, 96), p(177, 111), p(200, 43))
    val outside = Vine(p(148, 284), p(41, 293), p(7, 203), p(49, 151))
    val spray = Vine(p(96, 247), p(31, 225), p(47, 199), p(66, 196))
    val up = Vine(p(88, 168), p(108, 68), p(43, 135), p(66, 77))
    val top = Vine(p(117, 119), p(162, 61), p(105, 34), p(104, 56))
    val inward = Vine(p(112, 266), p(116, 242), p(62, 222), p(111, 185))
    val bud = Vine(p(163, 287), p(129, 270), p(157, 236), p(131, 220))
    val base = Vine(p(201, 295), p(153, 335), p(81, 306), p(49, 283))
    val spur = Vine(p(58, 256), p(38, 254), p(20, 265), p(16, 246))
    val side = Vine(p(113, 119), p(64, 97), p(23, 160), p(28, 114))
    val peak = Vine(p(182, 76), p(160, 93), p(135, 41), p(165, 32))
    val left = Vine(p(23, 203), p(8, 187), p(6, 140), p(29, 138))
    vine(lower, t, -1.15f, 2.35f, 3.8f)
    vine(upper, t, 1.2f, 2.06f, 3.5f)
    vine(outside, t, .28f, 2.35f, 2.3f)
    vine(inward, t, .42f, 1.7f, 1.65f)
    vine(up, t, 1.28f, 2.34f, 2.5f)
    vine(spray, t, .8f, 1.1f, 1.6f)
    vine(top, t, 2f, 2.18f, 1.8f)
    vine(bud, t, -.2f, 1.54f, 1.65f)
    vine(base, t, -.65f, 1.95f, 1.52f, gilt)
    vine(spur, t, 1.28f, 1.27f, 1.22f, gilt)
    vine(side, t, 2.22f, 1.76f, 1.36f, gilt)
    vine(peak, t, 2.8f, 1.73f, 1.51f, gilt)
    vine(left, t, 2.2f, 1.46f, 1.38f)
    fun leaves(v: Vine, start: Float, len: Float, N: Int, maxSize: Float, first: Int) {
        for (i in 1 until N) {
            val s = i.toFloat() / N
            val o = v.at(s)
            val delta = v.at(s + .01f) - o
            val angle = atan2(delta.y, delta.x) * 180f / PI.toFloat() + 90f
            val k = ease(
                t,
                start + len * (s * .76f + .11f) - .15f,
                start + len * (s * .76f + .11f) + .67f
            )
            leaf(
                o,
                angle + (if (i % 2 == 0) 44 else -59),
                maxSize * (.72f + .24f * sin(i * 1.72f)),
                k,
                (first + i) % 5
            )
        }
    }
    leaves(lower, -.94f, 2.1f, 11, 34f, 1)
    leaves(upper, 1.3f, 2.18f, 10, 26f, 2)
    leaves(outside, .64f, 2.15f, 10, 33f, 3)
    leaves(bud, .11f, 1.3f, 5, 21f, 3)
    leaves(inward, .68f, 1.54f, 5, 18f, 2)
    leaves(base, -.41f, 2f, 8, 19f, 3)
    leaves(up, 1.51f, 2.16f, 7, 28f, 0)
    leaves(peak, 3.1f, 1.45f, 5, 18f, 1)
    leaves(side, 2.54f, 1.63f, 7, 20f, 2)
    leaves(top, 2.41f, 1.82f, 5, 22f, 4)
    leaves(left, 2.44f, 1.4f, 4, 17f, 4)
    leaves(spur, 1.48f, 1.14f, 4, 15f, 3)
    tulip(outside.d, 9f, 32f, t, 2.52f)
    tulip(bud.d, 12f, 26f, t, 1.31f)
    tulip(up.d, 13f, 35f, t, 3.49f)
    flower(lower.at(.46f), 19f, t, .36f)
    flower(upper.at(.43f), 16f, t, 2.42f, true)
    flower(spray.d, 19f, t, 1.79f, true)
    flower(top.d, 11f, t, 4.03f, true)
    flower(peak.d, 9f, t, 4.28f)
    flower(inward.d, 10.5f, t, 2.08f)
    flower(outside.at(.35f), 12f, t, 1.38f)
    flower(base.d, 10f, t, 1.22f, true)
    flower(side.d, 8f, t, 3.72f)
    flower(spur.d, 7f, t, 2.5f, true)
    flower(left.d, 6f, t, 3.72f, true)
}

// Paper grain stays in two point batches while the stems unfurl.
private class PaperGrain {
    val gold = mutableListOf<Offset>()
    val light = mutableListOf<Offset>()
    val sparks: List<Offset>

    init {
        val rng = Random(42)
        repeat(2200) {
            val dots = if (it % 3 == 0) gold else light
            dots.add(p(rng.nextFloat() * 400, rng.nextFloat() * 342))
        }
        sparks = List(84) { p(rng.nextFloat() * 400, rng.nextFloat() * 278 + 31) }
    }
}

private val grain = PaperGrain()

internal fun DrawScope.garden(t: Float) {
    wash(butter, .26f, 200f, 189f, 240f)
    wash(shell, .87f, 200f, 159f, 99f)
    val s = ease(t, 1.8f, 4.75f)
    for (sign in listOf(1f, -1f)) {
        scale(sign, 1f, p(200, 0)) {
            // Gilding under the ink, visible before the colour reaches it.
            val arch = Path().apply {
                moveTo(199.9f, 309f)
                cubicTo(92f, 294f, 45f, 219f, 79f, 145f)
                cubicTo(104f, 92f, 175f, 99f, 200f, 27f)
            }
            drawPath(arch, gilt.a(.38f), style = Stroke(.9f))
            repeat(5) { i ->
                val pos = Vine(p(200, 277), p(91, 247), p(112, 129), p(200, 93)).at(i * .2f + .1f)
                glint(pos, 3.6f, saffron, .34f + .38f * s)
            }
            val a = Vine(p(200, 265), p(110, 235), p(131, 138), p(200, 101))
            vine(a, t, .38f, 2.6f, 1.1f, gilt)
            repeat(46) { i ->
                val o = a.at(i / 46f)
                val v = (o - p(200, 182))
                drawCircle(
                    gilt.a(.63f),
                    if (i % 5 == 0) 1.1f else .58f,
                    o + v * (6f / v.getDistance())
                )
            }
            garland(t)
        }
    }
    drawPoints(grain.gold, PointMode.Points, gilt.a(.11f), strokeWidth = .78f, cap = StrokeCap.Round)
    drawPoints(grain.light, PointMode.Points, paper.a(.16f), strokeWidth = .78f, cap = StrokeCap.Round)
    grain.sparks.forEachIndexed { i, point ->
        val x = point.x
        val y = point.y
        if (abs(x - 200) > 73) {
            val k = ease(t, 1.35f, 5.8f)
            val bright = sin(i * 1.6f + (t - max(0f, t - 4f).pow(2) / 6) * 1.8f) * .5f + .5f
            glint(p(x, y), 2f + bright * 1.8f, saffron, k * (.35f + bright * .62f))
        }
    }
    flower(p(200, 295), 17f, t, -.93f, true)
    flower(p(200, 48), 12f, t, 3.41f, true)
    glint(p(200, 24), 7f, gilt, .65f)
    glint(p(200, 224), 6f, gilt, .42f + .58f * s)
    glint(p(200, 239), 3f, gilt, .42f + .58f * s)
    wash(butter, .39f * s, 200f, 172f, 30f)
    bottom(paper, .93f)
}
