package com.example.quran.core.design.signature.art.garden

import com.example.quran.core.design.signature.WelcomeScene
import com.example.quran.core.design.signature.hex
import com.example.quran.core.design.signature.art.*

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

private val teal = hex(0x115e59)
private val malachite = hex(0x368773)
private val indigo = hex(0x234866)
private val lapis = hex(0x307094)
private val sky = hex(0x65a39d)
private val olive = hex(0x92a05a)
internal val saffron = hex(0xc5933d)
internal val gilt = hex(0xaa762f)
internal val butter = hex(0xf4d588)
private val rose = hex(0xba4636)
internal val shell = hex(0xfffbdf)
private val red = hex(0x8c2824)
internal val darkLeaf = hex(0x174943)
internal val paper = WelcomeScene.Garden.base
private fun DrawScope.botanical(o: Offset, angle: Float, k: Float, block: DrawScope.() -> Unit) {
    if (k <= .002f) return
    translate(o.x, o.y) { rotate(angle, Offset.Zero) { scale(k, k, Offset.Zero) { block() } } }
}

// Leaf silhouettes and paints are identical on both sides of the arch.
private val leafInks = listOf(teal, lapis, olive, malachite, indigo)
private val leafFills = leafInks.zip(listOf(malachite, sky, hex(0xbdbe69), hex(0x65ab86), lapis)) { a, b ->
    Brush.linearGradient(listOf(a, b), p(0, 0), p(4, -28))
}
private val blade = Path().apply {
    moveTo(0f, 0f)
    cubicTo(-4f, -4f, -10f, -15f, 7f, -30f)
    cubicTo(4f, -21f, 13f, -13f, 0f, 0f)
    close()
}
private val mid = Path().apply {
    moveTo(0f, 1f)
    quadraticTo(-1f, -13f, 7f, -30f)
}

internal fun DrawScope.leaf(o: Offset, angle: Float, n: Float, k: Float, kind: Int) {
    val color = leafInks[kind % leafInks.size]
    botanical(o, angle - 20 * (1 - k), k * n / 30f) {
        drawPath(blade, leafFills[kind % leafFills.size])
        drawPath(blade, color.a(.88f), style = Stroke(.62f))
        drawPath(mid, butter.a(.88f), style = Stroke(.72f))
        for (i in 0..3) {
            val y = 6 + 3 * i.toFloat()
            val x = .007f * y * y - .04f * y
            drawLine(shell.a(.58f), p(x, -y), p(x + 3.45f, -y - 5), .44f)
            drawLine(darkLeaf.a(.45f), p(x, -y - 1), p(x - 2.8f, -y - 5), .49f)
        }
    }
}

// Two layers of identical petals turn around each flower. Cache their contours and gradients.
private class Petal(val size: Float, wide: Float, outer: Color, inner: Color, edge: Color) {
    val blade = Path().apply {
        moveTo(0f, 1f)
        cubicTo(-wide * .47f, -size * .21f, -wide, -size * .95f, 0f, -size)
        cubicTo(wide, -size * .95f, wide * .47f, -size * .21f, 0f, 1f)
        close()
    }
    val fill = Brush.verticalGradient(listOf(outer, inner), startY = -size, endY = 0f)
    val outline = edge.a(.78f)
}

private val blueOuter = Petal(17.5f, 7.8f, hex(0x96c6c5), indigo, indigo)
private val redOuter = Petal(17.5f, 7.8f, hex(0xf4825b), red, red)
private val blueInner = Petal(11.6f, 7.9f, lapis, indigo, butter)
private val redInner = Petal(11.6f, 7.9f, rose, red, butter)
private val sepal = Petal(12f, 5f, malachite, darkLeaf, gilt)

private fun DrawScope.petal(petal: Petal) {
    drawPath(petal.blade, petal.fill)
    drawPath(petal.blade, petal.outline, style = Stroke(.6f))
    drawLine(shell.a(.66f), p(0, -petal.size * .23f), p(0, -petal.size * .82f), .54f)
}

internal fun DrawScope.flower(o: Offset, n: Float, t: Float, phase: Float, blue: Boolean = false) {
    val k = ease(t, phase, phase + 1.16f)
    val deep = if (blue) indigo else red
    botanical(o, -16f * (1 - k), n / 18f * k) {
        repeat(11) { i ->
            rotate(i * 360f / 11, Offset.Zero) {
                petal(if (blue) blueOuter else redOuter)
            }
        }
        val m = .22f + .78f * ease(t, phase + .38f, phase + 1.34f)
        scale(m, m, Offset.Zero) {
            repeat(7) { i ->
                rotate(17 + i * 360f / 7, Offset.Zero) {
                    petal(if (blue) blueInner else redInner)
                }
            }
            drawCircle(gilt, 5.6f, Offset.Zero)
            drawCircle(butter, 4f, Offset.Zero)
            drawCircle(deep, 1.9f, Offset.Zero)
            repeat(11) { i ->
                drawCircle(
                    shell,
                    .68f,
                    p(cos(PI2 * i / 11) * 5.1, sin(PI2 * i / 11) * 5.1)
                )
            }
        }
    }
}

internal fun DrawScope.tulip(o: Offset, angle: Float, n: Float, t: Float, phase: Float) {
    val k = ease(t, phase, phase + 1.2f)
    botanical(o, angle, n / 32 * k) {
        val s = ease(t, phase + .25f, phase + 1.66f)
        val tip = Path().apply {
            moveTo(0f, 0f)
            cubicTo(-10f, -8f, -3f, -24f, 0f, -34f)
            cubicTo(3f, -24f, 10f, -8f, 0f, 0f)
        }
        drawPath(tip, Brush.verticalGradient(listOf(rose, red), -34f, 0f))
        for (i in listOf(-1f, 1f)) scale(i, 1f, Offset.Zero) {
            rotate(s * 12, Offset.Zero) {
                val cup = Path().apply {
                    moveTo(0f, 0f)
                    cubicTo(13f, -5f, 9f, -20f, 13f, -32f)
                    cubicTo(4f, -22f, 1f, -17f, 0f, -11f)
                    close()
                }
                drawPath(cup, Brush.verticalGradient(listOf(hex(0xfb9567), rose, red), -32f, 0f))
                drawPath(cup, red, style = Stroke(.61f))
                val vein = Path().apply {
                    moveTo(1f, -3f)
                    quadraticTo(7f, -12f, 11f, -27f)
                }
                drawPath(vein, butter, style = Stroke(.73f))
            }
            rotate(47f, Offset.Zero) { petal(sepal) }
        }
        drawCircle(gilt, 2.1f, Offset.Zero)
    }
}
