package com.example.quran.core.design.signature.art

import com.example.quran.core.design.signature.WelcomeScene
import com.example.quran.core.design.signature.hex

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*
import kotlin.random.Random

private val gold = hex(0xffd184)
private val pearl = hex(0xfff4c9)
private val mint = hex(0x7fe3d2)
private val deep = hex(0x022127)
private const val POOL = 232f

internal fun DrawScope.water(t: Float) {
    val impact = 1.48f
    val settle = ease(t, 3.8f, 6.85f)
    val hit = ease(t, impact - .14f, impact + .12f) * (1 - ease(t, impact + .12f, impact + 1.6f))
    val lit = ease(t, 1.42f, 3.55f)
    val drift = t - .5f * max(0f, t - 4f).pow(2) / 3f
    vgrad(
        0f to hex(0x04151e),
        .39f to hex(0x07313d),
        .58f to hex(0x155059),
        .64f to hex(0x3c7c75),
        .685f to hex(0x0b3841),
        1f to WelcomeScene.Water.base
    )
    wash(mint, .13f + .17f * lit, 200f, 168f, 178f, 1.4f)
    val rng = Random(471)
    fun rand() = rng.nextFloat()
    // Moving veils of light in the air behind the single falling bead.
    repeat(38) {
        val x = rand() * 460 - 30
        val taper = 12f + rand() * 74
        val shift = sin(drift * .4f + it) * 11f
        val ray = Path().apply {
            moveTo(x + shift, 0f)
            lineTo(x + taper + shift, 0f)
            lineTo(200f + (x - 200) * .26f, POOL)
            close()
        }
        drawPath(
            ray,
            Brush.verticalGradient(
                0f to mint.a(.0f),
                .65f to mint.a(.009f + rand() * .015f),
                1f to mint.a(0f),
                endY = POOL
            )
        )
    }
    repeat(220) {
        val x = rand() * 400
        val y = rand() * 206
        val r = .14f + rand().pow(5) * .81f
        val a = .2f + rand() * .49f
        val ph = rand() * PI2
        val life = mix(.3f + .7f * sin(ph + drift * 1.9f).pow(2), .72f, settle)
        val loc = p(x + 1.9f * sin(ph + drift), y - drift * (.7f + r * 2))
        drawCircle(if (it % 4 == 0) mint else pearl, r, loc, alpha = life * a)
        if (r > .83f) {
            wash(gold, life * .26f, loc.x, loc.y, 7f)
            glint(loc, r * 3.1f, pearl, life * .87f)
        }
    }
    // A very fine astrolabe, quietly drawn around the mark.
    val seal = p(200, 142)
    val halo = ease(t, 2.4f, 5.75f)
    if (halo > 0f) {
        for ((i, r) in listOf(68f, 72f, 90f).withIndex()) {
            val sweep = if (i == 2) 119f else 157f
            for (sign in listOf(-1f, 1f)) drawArc(
                gold.a((if (i == 0) .52f else .24f) * halo),
                -90f,
                sign * sweep * halo,
                false,
                seal - p(r, r),
                Size(r * 2, r * 2),
                style = Stroke(if (i == 0) .74f else .53f)
            )
        }
        repeat(121) {
            val angle = (it - 60) * PI2 / 150f
            if (abs(angle) < halo * 2.52f) {
                val d = p(sin(angle), -cos(angle))
                val l = if (it % 10 == 0) 6f else if (it % 5 == 0) 3f else 1.15f
                drawLine(
                    gold.a(if (it % 5 == 0) .74f else .35f),
                    seal + d * 75f,
                    seal + d * (75f + l),
                    .62f
                )
            }
        }
        for (i in -2..2) {
            val angle = i * PI2 / 6
            val v = seal + p(sin(angle), -cos(angle)) * 90f
            if (halo > abs(i) * .35f) {
                wash(gold, .28f, v.x, v.y, 8f)
                glint(v, if (i == 0) 7f else 4f, pearl, halo)
            }
        }
    }
    wash(gold, lit * .27f, 200f, 151f, 67f)
    wash(gold, lit * .29f, 200f, 151f, 23f)
    wash(gold, .24f + hit * .51f, 200f, POOL - 5, 153f, .13f)
    // The pool reflects the brightest column. Each moving facet keeps its own length.
    clipRect(0f, 212f, 400f, 354f) {
        for (i in 0..1200) {
            val x = rand() * 464 - 32
            val k = rand()
            val y = 212 + k * k * 138
            val l = 1 + rand() * 14 * (.6f + k)
            val d = x - 200
            val shift = sin(x * .15f + y * 1.3f + drift * 2f) * k * 7
            val a = (.04f + .28f * rand()) * ease(y, 212f, 220f)
            drawLine(
                if (i % 2 == 0) mint.a(a * .76f) else deep.a(a * 2.25f),
                p(x + shift, y),
                p(x + shift + l, y + .38f * sin(i.toFloat())),
                .24f + rand() * .76f
            )
            val shimmer = exp(-d * d / (80 + 950 * k * k))
            if (shimmer > .06f) drawLine(
                gold.a(a * shimmer * 2.9f),
                p(x + shift - l * .52f, y),
                p(x + shift + l * .52f, y),
                .6f + k * .45f
            )
        }
        wash(gold, .21f + .36f * hit, 200f, POOL + 3, 88f, .28f)
        // The returning water flattens behind the wave crest.
        for (i in 5 downTo 0) {
            val age = t - impact - i * .36f
            if (age < 0) continue
            val r = (1 - exp(-age * .65f)) * (252 - i * 32f)
            val h = r * .201f
            val o = p(200, POOL + h * .76f)
            val a = ease(age, 0f, .19f) * (.95f - .55f * ease(age, .65f, 4.6f))
            fun arc(rad: Float, dy: Float, start: Float, span: Float, c: Color, thick: Float) {
                val ry = h * rad / max(1f, r)
                drawArc(
                    c,
                    start,
                    span,
                    false,
                    p(o.x - rad, o.y - ry + dy),
                    Size(rad * 2, ry * 2),
                    style = Stroke(thick, cap = StrokeCap.Round)
                )
            }
            arc(r, 2f, 0f, 360f, deep.a(a * .82f), 3.7f)
            arc(r, 0f, 0f, 360f, mint.a(a * .4f), 1.25f)
            arc(r, 0f, 9f, 161f, gold.a(a), 1.03f)
            arc(r, .4f, 62f, 57f, pearl.a(a), 1.8f)
            arc(r, -1.2f, 193f, 144f, gold.a(a * .54f), .9f)
            arc(r * .947f, 0f, 38f, 93f, mint.a(a * .58f), .76f)
            repeat(12) { j ->
                val ang = (j * 31 + i * 131) % 360 + sin(drift + j + i) * 6
                arc(r, .5f, ang, 1.2f + j % 4, pearl.a(a * .87f), 1.18f)
            }
        }
    }
    if (t < impact) {
        val k = u(t, .36f, impact)
        val y = 38f + (POOL - 38f) * k * k
        val x = 200f
        wash(gold, .37f, x, y, 32f)
        drawLine(
            Brush.verticalGradient(listOf(gold.a(0f), gold.a(.84f)), startY = 0f, endY = y),
            p(x, 0),
            p(x, y),
            .72f
        )
        val head = Path().apply {
            moveTo(x, y - 15f - 17 * k)
            cubicTo(x + .5f, y - 9, x + 7, y - 6, x + 7, y)
            arcTo(Rect(x - 7, y - 7, x + 7, y + 7), 0f, 180f, false)
            cubicTo(x - 7, y - 6, x - .5f, y - 9, x, y - 15 - 17 * k)
            close()
        }
        drawPath(
            head,
            Brush.radialGradient(listOf(pearl, gold, hex(0xce7632)), p(x - 2, y + 2), 10f)
        )
        drawPath(head, pearl, style = Stroke(.7f))
        drawCircle(pearl, 1.8f, p(x - 2, y - 2))
        wash(gold, .42f, 200f, POOL, 7f + 22f * k, .22f)
    }
    val a = t - impact
    if (a >= 0f) {
        wash(pearl, hit * .9f, 200f, POOL, 49f, .31f)
        repeat(37) {
            val v = rand() * 120 + 42
            val vx = (rand() - .5f) * 182
            val life = 2 * v / 423
            val radius = .34f + 1.47f * rand()
            if (a < life) {
                val o = p(200 + vx * a, POOL - v * a + 211.5f * a * a)
                drawCircle(if (it % 2 == 0) gold else pearl, radius, o, alpha = 1 - a / life)
            }
        }
        val crest = sin(PI.toFloat() * u(a, 0f, .84f))
        if (crest > .001f) {
            val jet = Path().apply {
                moveTo(178f, POOL + 1)
                cubicTo(196f, POOL, 197f, POOL - crest * 10, 200f, POOL - crest * 21)
                cubicTo(203f, POOL - crest * 10, 204f, POOL, 222f, POOL + 1)
                close()
            }
            drawPath(
                jet,
                Brush.verticalGradient(listOf(pearl, gold.a(.42f)), POOL - 21 * crest, POOL + 1),
                alpha = crest
            )
            drawCircle(pearl, 2.1f * crest, p(200, POOL - 28 * crest))
        }
        val rise = ease(t, 1.63f, 3.25f)
        val y = POOL - 81 * rise
        wash(pearl, .46f, 200f, y, 15f)
        drawCircle(pearl, 3f + 5 * rise, p(200, y), alpha = 1 - ease(t, 3.2f, 3.8f))
    }
    bottom(WelcomeScene.Water.base, .79f)
}
