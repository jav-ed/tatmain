package com.example.quran.core.design.marks.quran.book

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

internal fun DrawScope.drawGlow(c: Offset, rx: Float, ry: Float, ink: Color) {
    scale(1f, ry / rx, c) {
        drawCircle(Brush.radialGradient(listOf(ink, ink.copy(alpha = 0f)), c, rx), rx, c)
    }
}

private val STAND_SIDES = floatArrayOf(1f, -1f)
private val STUDS = floatArrayOf(22f, 128f, 75f)
private val HINGES = floatArrayOf(20f, 23f, 85f, 88f)
private val stand = Path().apply {
    moveTo(22f, 94f)
    cubicTo(36f, 92f, 48f, 96f, 73f, 104f)
    cubicTo(80f, 106f, 91f, 110f, 104f, 116f)
    lineTo(103f, 118.5f)
    lineTo(99f, 118.5f)
    cubicTo(92f, 111f, 88f, 117f, 83f, 111f)
    cubicTo(79f, 108f, 72f, 108f, 67f, 106f)
    lineTo(26f, 98f)
    close()
}

private val rail = Path().apply {
    moveTo(16.5f, 94f)
    quadraticTo(18f, 96.2f, 25f, 96.2f)
    lineTo(125f, 96.2f)
    quadraticTo(132f, 96.2f, 133.5f, 94f)
    quadraticTo(132f, 100.8f, 123.5f, 100.8f)
    lineTo(26.5f, 100.8f)
    quadraticTo(18f, 100.8f, 16.5f, 94f)
    close()
}

internal fun DrawScope.drawStand(dark: Boolean) {
    drawGlow(Offset(75f, 118f), 56f, 4f, if (dark) gold.copy(.17f) else cedar.copy(.22f))
    for (side in STAND_SIDES) scale(side, 1f, Offset(75f, 105f)) {
        drawPath(
            stand,
            Brush.linearGradient(
                listOf(cedar, Color(0xff905632), cedar, Color(0xffa46336)),
                Offset(34f, 98f),
                Offset(103f, 120f)
            )
        )
        drawPath(stand, if (dark) bronze else shadow, style = Stroke(.46f, join = StrokeJoin.Round))
        drawLine(gold, Offset(39f, 95.8f), Offset(99f, 115.5f), .63f)
        for (i in 0..7) {
            val x = 78f + i * 2.7f
            val c = Offset(x, 107f + (x - 78) * .365f)
            rotate(65f, c) { drawRect(pale.copy(.8f), c - Offset(.39f, .39f), Size(.78f, .78f)) }
        }
    }
    // A brass-edged rest supports the book both open and closed.
    drawPath(rail, Brush.verticalGradient(listOf(cedar, Color(0xff9d5a31), cedar), 95f, 101f))
    drawPath(rail, if (dark) bronze else shadow, style = Stroke(.46f))
    drawLine(gold, Offset(23f, 98.2f), Offset(127f, 98.2f), .5f)
    for (x in STUDS) {
        val c = Offset(x, 98.2f)
        rotate(45f, c) { drawRect(gold, c - Offset(.94f, .94f), Size(1.88f, 1.88f)) }
    }
    drawGlow(Offset(75f, 96.8f), 50f, 2f, black(.3f))
    drawCircle(cedar, 2.1f, Offset(75f, 106.4f))
    drawCircle(brass, 1.35f, Offset(75f, 106.4f))
    drawCircle(deep, .6f, Offset(75f, 106.4f))
}

internal fun DrawScope.drawBinding(dark: Boolean, t: Float, front: Boolean) {
    val face = BookArt.cover
    drawPath(face, silk)
    clipPath(face) {
        val grain = if (dark) Color.White.copy(alpha = .042f) else Color.White.copy(alpha = .032f)
        for (i in 0..65) {
            val x = 20f + i * 1.1f
            drawLine(grain, Offset(x, 12f), Offset(x - 10f, 96f), .24f)
        }
        drawRect(
            Brush.horizontalGradient(
                listOf(
                    Color.Black.copy(.32f),
                    Color.Transparent,
                    Color.White.copy(.1f),
                    Color.Transparent,
                    Color.Black.copy(.46f)
                ), 21f, 75f
            ), Offset(21f, 14f), Size(54f, 80f)
        )
        val center = 14f + smooth(.02f, 1.23f, t) * 105f
        val gleam = Brush.linearGradient(
            listOf(Color.Transparent, Color(0xffffde91).copy(alpha = .18f), Color.Transparent),
            Offset(center - 18f, 46f), Offset(center + 9f, 56f)
        )
        drawRect(gleam, Offset(20f, 10f), Size(58f, 90f))
        if (front) {
            val light = Brush.linearGradient(
                listOf(gold, pale, Color.White, pale, gold),
                Offset(center - 13, 46f),
                Offset(center + 6f, 56f)
            )
            val gilt = BookArt.coverGilt
            val inlay = BookArt.coverInlay
            translate(.21f, .4f) {
                drawPath(gilt, deep, style = Stroke(.66f)); drawPath(
                inlay,
                deep
            )
            }
            drawPath(gilt, light, style = Stroke(.36f, join = StrokeJoin.Round))
            drawPath(inlay, light)
        } else {
            drawPath(BookArt.insideGilt, brass, style = Stroke(.48f))
            drawPath(BookArt.insideInlay, brass)
        }
    }
    drawPath(face, if (dark) gold else deep, style = Stroke(.87f))
    drawLine(black(.5f), Offset(72.8f, 15f), Offset(72.8f, 93f), 1.2f)
    drawLine(pale.copy(.65f), Offset(73.6f, 15f), Offset(73.6f, 93f), .36f)
}

internal fun DrawScope.drawPageBlock(t: Float, right: Boolean) {
    val side = if (right) -1f else 1f
    scale(side, 1f, Offset(75f, 55f)) {
        drawRoundRect(deep, Offset(20f, 17f), Size(55f, 80.8f), CornerRadius(3.2f))
        val x = 18f + smooth(1.05f, 2.8f, t) * 90
        val leafEdge =
            Brush.horizontalGradient(listOf(bronze, gold, pale, gold, bronze, gold), x - 44, x + 55)
        drawRoundRect(leafEdge, Offset(22f, 18f), Size(53f, 78.1f), CornerRadius(2f))
        for (k in 0..3) drawLine(
            cedar.copy(.5f),
            Offset(23f, 92.4f + k),
            Offset(75f, 92.4f + k),
            .29f
        )
        drawLine(pale.copy(.6f), Offset(22.8f, 94f), Offset(22.8f, 22f), .3f)
    }
}

internal fun DrawScope.turnCover(t: Float, isDark: Boolean, turn: Float) {
    val angle = turn * PI.toFloat()
    val axis = cos(angle)
    val lift = sin(angle)
    val pivot = Offset(75f, 54f)
    // Rotate the rigid board about the spine. The raised edge moves towards the eye.
    val m = Matrix()
    m.values[0] = axis
    m.values[1] = lift * .143f
    m.values[3] = lift / 450f
    val off = 1.65f * lift
    if (lift > .01f) {
        val perspective = 1f / (1f - 54f * lift / 450f)
        val x = 75f - 54f * axis * perspective
        drawLine(
            bronze,
            Offset(x, 54f + (-40f - 54f * .143f * lift) * perspective),
            Offset(x, 54f + (40f - 54f * .143f * lift) * perspective),
            2.1f * lift
        )
    }
    if (axis > .03f) {
        val side = axis * 3.1f
        drawRoundRect(
            Brush.horizontalGradient(listOf(deep, jade, deep), 75f, 75f + side),
            Offset(75f, 14f),
            Size(side, 80f),
            CornerRadius(1.4f)
        )
        for (y in HINGES) drawLine(gold, Offset(75f, y), Offset(75f + side, y), .51f)
    }
    // The thin gilded edge alone is visible at ninety degrees.
    if (abs(axis) < .004f) return
    translate(pivot.x, pivot.y) {
        withTransform({ transform(m) }) {
            translate(-pivot.x, -pivot.y) {
                translate(-off, 1.2f) { drawPath(BookArt.cover, bronze) }
                drawBinding(isDark, t, axis > 0)
                drawPath(BookArt.cover, black((.35f * lift).coerceIn(0f, 1f)))
            }
        }
    }
}
