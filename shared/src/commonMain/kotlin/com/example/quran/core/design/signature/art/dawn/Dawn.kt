package com.example.quran.core.design.signature.art.dawn

import com.example.quran.core.design.signature.WelcomeScene
import com.example.quran.core.design.signature.hex
import com.example.quran.core.design.signature.art.*

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*
import kotlin.random.Random

internal const val SHORE = 226f
internal val apricot = hex(0xffbf78)
internal val peach = hex(0xffdfac)
internal val dawnWhite = hex(0xfff8de)
internal val pine = hex(0x16192e)
private fun DrawScope.fir(x: Float, y: Float, h: Float, ink: Color, bend: Float, seed: Int) {
    val r = Random(seed)
    val path = Path()
    fun trunk(k: Float) = x + bend * k * k
    path.moveTo(trunk(1f), y - h)
    for (sign in listOf(1f, -1f)) {
        path.moveTo(trunk(1f), y - h)
        for (i in 0..17) {
            val k = .97f - .045f * i
            val l = (.024f + .17f * (1 - k)) * h * (.53f + r.nextFloat() * .62f)
            val h0 = y - h * k
            path.lineTo(trunk(k) + l * .52f * sign, h0 + .013f * h)
            path.lineTo(trunk(k) + l * sign, h0 + .057f * h)
            path.lineTo(trunk(k) + l * .66f * sign, h0 + .054f * h)
            path.lineTo(trunk(k) + l * .8f * sign, h0 + .08f * h)
            path.lineTo(trunk(k) + l * .22f * sign, h0 + .044f * h)
        }
        path.lineTo(x, y)
        path.close()
    }
    drawLine(ink, p(x, y), p(trunk(.86f), y - h * .86f), h * .021f)
    drawPath(path, ink)
}

private fun DrawScope.bird(x: Float, y: Float, w: Float, phase: Float, shade: Color) {
    val k = cos(phase) * .34f + .12f
    val bird = Path().apply {
        moveTo(-w, -w * k)
        quadraticTo(-w * .54f, -w * (k + .19f), 0f, -.5f)
        quadraticTo(w * .37f, -w * (k + .26f), w, -w * (k + .09f))
        quadraticTo(w * .36f, -w * (k + .09f), 0f, 1.43f)
        quadraticTo(-w * .51f, -w * (k + .053f), -w, -w * k)
        close()
    }
    translate(x, y) { drawPath(bird, shade) }
}

internal fun DrawScope.dawn(t: Float, terrain: DawnTerrain) {
    val k = ease(t, .1f, 5.25f)
    val sun = ease(t, .45f, 4.5f)
    val time = t - (max(0f, t - 4f).pow(2f) / 6f)
    val sky0 = col(0x0b1230, 0x22345e, k)
    val sky1 = col(0x282953, 0x965574, k)
    val sky2 = col(0x534569, 0xf58a76, k)
    val sky3 = col(0xae717f, 0xffd692, k)
    val face = col(0x2d2b52, 0xc56972, k)
    val sy = 213f - 82 * sun
    val rng = Random(544)
    fun rand() = rng.nextFloat()
    vgrad(
        0f to sky0,
        .21f to sky1,
        .414f to sky2,
        .615f to sky3,
        .674f to face,
        1f to WelcomeScene.Dawn.base
    )
    wash(apricot, k * .32f, 200f, sy + 8, 177f, .87f)
    // The highest stars remain visible until dawn reaches them.
    repeat(238) { i ->
        val x = rand() * 400
        val y = rand() * 162
        val lum = rand() * .65f + .23f
        val a = lum * (1 - k * (.62f + y / 250f)) * (.72f + .28f * cos(time * 2.7f + i))
        val r = .22f + rand().pow(5) * .98f
        drawCircle(dawnWhite.a(a), r, p(x, y))
        if (r > .96f) {
            glint(p(x, y), r * 3.3f, peach, a)
            wash(peach, .33f * a, x, y, 8f)
        }
    }
    // Long broken streaks of high cloud catch light first on their lower edges.
    repeat(39) { i ->
        val y = rand() * 104 + 23
        val x = rand() * 540 - 120 + time * (1f + rand() * 3.4f)
        val w = rand() * 119 + 16
        val h = rand().pow(2) * 6 + .42f
        val c = Path().apply {
            moveTo(x - w * .1f, y)
            for (j in 0..13) {
                val v = j / 13f
                val a = sin(PI.toFloat() * v)
                quadraticTo(
                    x + w * (v - .036f),
                    y - h * a * (1 + rand()),
                    x + w * v,
                    y - h * a * (.62f + rand())
                )
            }
            cubicTo(x + w * .71f, y + h * .34f, x + w * .22f, y + h * .14f, x - w * .1f, y)
            close()
        }
        val alpha = .14f + .27f * rand()
        drawPath(
            c,
            Brush.verticalGradient(
                listOf(sky0.a(alpha), col(0x69648a, 0xffb180, k).a(alpha)),
                y - h * 1.7f,
                y + .2f
            )
        )
        drawLine(
            peach.a(.36f * k * rand()),
            p(x + w * .21f, y + .2f),
            p(x + w * .78f, y - .07f),
            .47f
        )
    }
    // The sun comes to rest at the centre of Tatmain’s dot.
    wash(apricot, .72f, 200f, sy, 97f)
    wash(peach, .91f, 200f, sy, 41f)
    val rays = Random(18)
    repeat(25) {
        val ang = rays.nextFloat() * PI2
        val r = 40f + 92 * rays.nextFloat()
        val a = ang + .024f + .11f * rays.nextFloat()
        val o = p(200, sy)
        val ray = Path().apply {
            moveTo(200f, sy)
            lineTo(200 + r * cos(ang), sy + r * sin(ang))
            lineTo(200 + r * cos(a), sy + r * sin(a))
            close()
        }
        drawPath(ray, Brush.radialGradient(listOf(peach.a(.12f * sun), peach.a(0f)), o, r))
    }
    drawCircle(dawnWhite, 12f - 5.1f * ease(t, 3.35f, 5.25f), p(200, sy))
    wash(dawnWhite, .63f * sun, 200f, sy, 45f, .037f)
    clipRect(0f, 0f, 400f, SHORE) {
        terrain.draw(this, t, k, false)
    }
    clipRect(0f, SHORE, 400f, 354f) {
        scale(1f, -.92f, p(200, SHORE)) { terrain.draw(this, t, k, true) }
        drawRect(
            Brush.verticalGradient(
                listOf(face.a(.25f), WelcomeScene.Dawn.base.a(.89f)),
                startY = SHORE,
                endY = 337f
            ), p(0, SHORE), Size(400f, 136f)
        )
        wash(apricot, .23f + sun * .27f, 200f, 228f, 137f, .09f)
        wash(peach, .54f * sun, 200f, 256f, 23f, 2.4f)
        for (i in 0..1230) {
            val n = rand()
            val y = SHORE + 115 * n * n
            val x = rand() * 438 - 18
            val f = sin(2.7f * time + 137 * n + x * .23f)
            val loc = p(x + f * 7 * n, y)
            val w = rand() * 22 * n + 2
            val c = if (i % 3 == 0) sky2 else pine
            drawLine(c.a(.10f + rand() * .39f), loc, loc + p(w, f * .42), .34f + rand() * 1.04f * n)
        }
        for (i in 0..107) {
            val v = rand()
            val y = SHORE + v * 113
            val d = (rand() - .5f) * (2 + 48 * v) + sin(time * 2.8f + v * 68) * 5
            val w = rand() * (2 + v * 13)
            val a = (.6f + .4f * sin(time * 4f + v * 125)) * (.35f + .65f * sun)
            drawLine(
                if (i % 4 == 0) peach.a(a) else dawnWhite.a(a),
                p(200 + d - w, y),
                p(200 + d + w, y),
                .6f + v * 1.05f
            )
        }
    }
    val flock = listOf(
        Triple(0f, 0f, 9f),
        Triple(-22f, 12f, 7.3f),
        Triple(-34f, -8f, 6f),
        Triple(-50f, 21f, 4.8f),
        Triple(27f, 8f, 4f)
    )
    for ((i, b) in flock.withIndex()) {
        val x = -23f + time * 28f + b.first
        val y = 83f + 13f * cos(.86f * time) + b.second + sin(i + time * 3f) * 1.8f
        bird(x, y, b.third, i * 2f + time * (4.4f + i * .21f), pine)
    }
    for (sign in listOf(1f, -1f)) {
        scale(sign, 1f, p(200, 0)) {
            val bank = Path().apply {
                moveTo(-5f, 220f)
                quadraticTo(30f, 263f, 87f, 297f)
                lineTo(141f, 342f)
                lineTo(200f, 355f)
                lineTo(-5f, 355f)
            }
            drawPath(bank, pine)
            repeat(28) {
                val x = rand() * 99
                val y = 240f + x * .83f + rand() * 8
                val h = (.25f + rand() * .7f) * (135f - x * 1.23f)
                fir(x, y, h, pine, h * .035f * sin(it + time), it + 1)
            }
            fir(13f + 4 * sign, 273f, 170f + sign * 20, pine, 6f + sin(time), 52)
            fir(38f, 284f, 103f - 20 * sign, pine, -3f + sin(time + .4f), 73)
            fir(23f, 299f, 158f - 15 * sign, hex(0x101326), -3f + sin(time + 1.6f), 53)
            fir(46f, 317f, 94f - 19 * sign, hex(0x101326), 3f + sin(time + 1.1f), 93)
            fir(9f, 302f, 122f - 16 * sign, hex(0x101326), 3f + sin(time + 1.1f), 23)
            repeat(114) {
                val x = rand() * 112f
                val y = 263f + rand() * 80
                val a = ease(t, 1.8f, 4.4f) * (.5f + .5f * cos(time * 1.9f + it))
                if (y > 263 + x * .61f) drawCircle(apricot.a(a), rand() * 1.2f + .25f, p(x, y))
            }
        }
    }
    bottom(WelcomeScene.Dawn.base, .83f)
}
