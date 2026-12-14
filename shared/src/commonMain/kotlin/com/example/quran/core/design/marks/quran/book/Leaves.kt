package com.example.quran.core.design.marks.quran.book

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

private val ivory = Brush.horizontalGradient(
    listOf(
        Color(0xffdbc191),
        paper,
        Color(0xfffffbee),
        Color(0xfff8ecd0),
        Color(0xffd5b684)
    ), 23f, 75f
)
private val ink = Color(0xff322819)
private val jadePaper =
    Brush.linearGradient(listOf(Color(0xff0f4745), deep, jade), Offset(20f, 23f), Offset(78f, 84f))

internal fun DrawScope.drawPage(t: Float, right: Boolean) {
    scale(if (right) -1f else 1f, 1f, Offset(75f, 54f)) {
        val panel = BookArt.paper
        drawPath(panel, ivory)
        drawPath(panel, bronze, style = Stroke(.46f))
        clipPath(panel) {
            val gilt = BookArt.border
            drawPath(gilt, bronze, style = Stroke(.34f))
            drawPath(BookArt.corners, bronze)
            drawPath(BookArt.frame, bronze, style = Stroke(.45f))
            if (right) {
                val panelRect = Offset(31.3f, 23.3f)
                drawRoundRect(jadePaper, panelRect, Size(37f, 61.4f), CornerRadius(1.7f))
                drawRoundRect(
                    brass,
                    panelRect,
                    Size(37f, 61.4f),
                    CornerRadius(1.7f),
                    style = Stroke(.7f)
                )
                clipRect(31.6f, 23.7f, 68f, 84.2f) {
                    scale(.82f, .86f, Offset(49.7f, 54f)) {
                        drawPath(BookArt.insideGilt, brass, style = Stroke(.43f))
                        drawPath(BookArt.insideInlay, brass)
                    }
                    val mid = Offset(49.7f, 54f)
                    for (k in 0..15) rotate(22.5f * k, mid) {
                        val len = if (k % 2 == 0) 14.2f else 12.8f
                        drawLine(
                            gold.copy(.48f),
                            mid - Offset(0f, 10f),
                            mid - Offset(0f, len),
                            .32f
                        )
                        drawCircle(pale, .4f, mid - Offset(0f, len))
                    }
                    val sheen = 120 * smooth(3.21f, BOOK_TOTAL_SECONDS, t)
                    drawRect(
                        Brush.linearGradient(
                            listOf(
                                Color.Transparent,
                                pale.copy(.16f),
                                Color.Transparent
                            ), Offset(sheen - 19f, 53f), Offset(sheen, 60f)
                        ), Offset(29f, 20f), Size(40f, 68f)
                    )
                }
            } else {
                BookArt.lines.forEachIndexed { i, line ->
                    val fraction = smooth(2.12f + .117f * i, 2.52f + .117f * i, t)
                    if (fraction > 0f) clipRect(66.3f - 33.8f * fraction, 24f, 66.4f, 84f) {
                        drawPath(line, ink, style = Stroke(.79f, cap = StrokeCap.Round))
                    }
                }
            }
            drawRect(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, cedar.copy(.22f)),
                    66f,
                    75f
                ), Offset(66f, 15f), Size(9f, 78f)
            )
        }
    }
}

private const val STRIPS = 28

/** Each book instance owns its buffers. The two leaves draw sequentially and can share them. */
internal class LeafGeometry {
    val top = Edge()
    val bottom = Edge()
    val silhouette = Path()
    val surface = Path()
    val border = Path()
    val ribbon = Path()

    class Edge {
        private val xs = FloatArray(STRIPS + 1)
        private val ys = FloatArray(STRIPS + 1)
        operator fun get(i: Int) = Offset(xs[i], ys[i])
        operator fun set(i: Int, point: Offset) {
            xs[i] = point.x; ys[i] = point.y
        }
    }
}

internal fun DrawScope.turnLeaf(geometry: LeafGeometry, turn: Float, second: Boolean) {
    if (turn >= 1f && second) return
    val p = turn * PI.toFloat()
    val bow = sin(p)
    // Integrate the bend from the spine out so the free edge trails the turn.
    val steps = STRIPS
    val top = geometry.top
    val bottom = geometry.bottom
    var x = 0f
    var z = 0f
    for (i in 0..steps) {
        val u = i.toFloat() / steps
        if (i > 0) {
            val angle = p + bow * (.68f - 1.32f * u)
            x -= 50f / steps * cos(angle)
            z += 50f / steps * sin(angle)
        }
        val f = 1f / (1 - z / 425f)
        val bend = sin(u * PI.toFloat()) * bow
        top[i] = Offset(75 + x * f, 54 + (-37.45f - .17f * z - 1.65f * bend) * f)
        bottom[i] = Offset(75 + x * f + bow * u * 1.1f, 54 + (37.45f - .17f * z - 1.65f * bend) * f)
    }
    val shape = geometry.silhouette.apply {
        reset()
        moveTo(top[0].x, top[0].y)
        for (i in 1..steps) lineTo(top[i].x, top[i].y)
        for (i in steps downTo 0) lineTo(bottom[i].x, bottom[i].y)
        close()
    }
    val edge = top[steps].x
    val front = if (edge > 75) 1f else -1f
    if (bow > .1f) {
        val width = bow * 11f
        val where = (edge + front * .48f * width).coerceIn(26f, 124f)
        scale(1f, 47f / width, Offset(where, 55f)) {
            val at = Offset(where, 55f)
            drawCircle(
                Brush.radialGradient(
                    listOf(shadow.copy(.34f * bow), Color.Transparent),
                    at,
                    width
                ), width, at
            )
        }
    }
    // Draw the two facing parts of a curling leaf separately. They overlap near the apex.
    val split = (0..steps).maxBy { top[it].x }
    translate(front * bow * 2f, 1.3f + 2.7f * bow) { drawPath(shape, shadow.copy(.13f)) }
    fun drawSide(start: Int, end: Int, back: Boolean) {
        if (end <= start || abs(top[start].x - top[end].x) < .02f) return
        val leaf = geometry.surface.apply {
            reset()
            moveTo(top[start].x, top[start].y)
            for (i in start + 1..end) lineTo(top[i].x, top[i].y)
            for (i in end downTo start) lineTo(bottom[i].x, bottom[i].y)
            close()
        }
        val glow = lerp(paper, Color.White, .45f * bow)
        val tones = if (back) listOf(Color(0xffcfb587), glow, paper, Color(0xffecd4aa))
        else listOf(Color(0xffccaf7e), paper, glow, Color(0xffe6c997))
        drawPath(
            leaf,
            Brush.linearGradient(
                tones,
                Offset(top[start].x, 50f),
                Offset(top[end].x, 50f + .6f * bow)
            )
        )
        val frame = geometry.border.apply { reset() }
        val low = max(2, start)
        val high = min(steps - 2, end)
        if (high > low) {
            for (i in low..high) {
                val a = top[i] * .93f + bottom[i] * .07f
                if (i == low) frame.moveTo(a.x, a.y) else frame.lineTo(a.x, a.y)
            }
            for (i in high downTo low) {
                val a = bottom[i] * .93f + top[i] * .07f
                frame.lineTo(a.x, a.y)
            }
            frame.close()
            drawPath(frame, bronze.copy(.75f), style = Stroke(.36f))
        }
        if (back && second && edge > 75.6f) {
            val m = Matrix()
            m.values[0] = x / 50.5f
            m.values[1] = -.17f * z / 50.5f
            m.values[3] = -z / (425f * 50.5f)
            clipPath(leaf) {
                translate(75f, 54f) {
                    withTransform({ transform(m) }) {
                        translate(-75f, -54f) { drawPage(3f, true) }
                    }
                }
                drawPath(
                    leaf,
                    Brush.horizontalGradient(
                        listOf(
                            black(.16f * bow),
                            Color.Transparent,
                            pale.copy(.16f * bow)
                        ), 75f, edge
                    )
                )
            }
        }
        drawPath(leaf, bronze, style = Stroke(.38f))
    }
    drawSide(0, split, true)
    drawSide(split, steps, false)
}

internal fun DrawScope.bookmark(pose: BookPose, ribbon: Path) {
    val progress = pose.ribbon
    val t = pose.time
    if (progress <= 0f) return
    val end = 21f + progress * 85f
    val sway =
        sin(progress * PI.toFloat()) * 3f + sin((t - 3.8f).coerceIn(0f, .65f) * 9.67f) * 1.6f *
                (1 - smooth(3.8f, 4.45f, t))
    ribbon.apply {
        reset()
        moveTo(73.72f, 21f)
        lineTo(73.72f, end - 12f * progress)
        quadraticTo(73.72f + sway, end - 5f * progress, 73.72f + sway, end)
        lineTo(75f + sway, end - 3.3f * progress)
        lineTo(76.28f + sway, end)
        quadraticTo(76.28f + sway, end - 5f * progress, 76.28f, end - 12f * progress)
        lineTo(76.28f, 21f)
        close()
    }
    translate(.65f, .4f) { drawPath(ribbon, black(.3f)) }
    drawPath(
        ribbon,
        Brush.verticalGradient(listOf(bronze, pale, gold, bronze, pale, gold), 21f, 105f)
    )
    drawPath(ribbon, cedar, style = Stroke(.28f))
}
