package com.example.quran.feature.prayer.qibla

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.PI
import kotlin.math.sin

internal enum class Lesson { Flat, Away, Eight }

// A bounded demonstration, never a compass or a timer for sensor recovery.
@Composable
internal fun PhoneGuide(lesson: Lesson, replay: Int) {
    val ink = QuranTheme.colors
    val reduced = LocalSystemReducesMotion.current
    val motion = remember(lesson, replay, reduced) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(motion) {
        if (!reduced) motion.animateTo(1f, tween(if (lesson == Lesson.Eight) 2 * Motion.SKY_MILLIS else Motion.HAND_PASS_MILLIS, easing = LinearEasing))
    }
    Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
        val r = size.minDimension / 2
        val gold = ink.heroOrnament
        val line = ink.onHero
        val depth = ink.heroDeep
        val t = motion.value
        val ease = t * t * (3 - 2 * t)
        drawCircle(ink.ornament.copy(alpha = .7f), r * .99f, style = Stroke(.008f * r))
        drawCircle(Brush.radialGradient(listOf(ink.hero, depth), radius = r), r * .94f)
        drawCircle(gold.copy(alpha = .5f), r * .90f, style = Stroke(.008f * r))
        when (lesson) {
            Lesson.Eight -> {
                fun at(a: Double) = center + Offset(.65f * r * sin(a).toFloat(), -.36f * r * sin(2 * a).toFloat())
                val track = Path().apply {
                    moveTo(center.x, center.y)
                    for (n in 1..120) at(2 * PI * n / 120).let { lineTo(it.x, it.y) }
                }
                drawPath(track, gold, style = Stroke(.018f * r))
                val angle = 4 * PI * t + PI / 3
                val point = at(angle)
                rotate(24 * sin(angle).toFloat(), point) {
                    phone(point, .23f * r, gold, depth, line)
                }
            }
            Lesson.Away -> {
                val magnet = center - Offset(.47f * r, 0f)
                rotate(-24f, magnet) {
                    val y = magnet.y + .05f * r
                    drawArc(gold, 0f, 180f, false, Offset(magnet.x - .14f * r, y - .14f * r),
                        Size(.28f * r, .28f * r), style = Stroke(.083f * r))
                    for (side in listOf(-1, 1)) {
                        val end = Offset(magnet.x + side * .14f * r, y)
                        drawLine(gold, end, end - Offset(0f, .18f * r), .083f * r)
                        drawLine(line, end - Offset(0f, .2f * r), end - Offset(0f, .29f * r), .083f * r)
                    }
                }
                for (i in 1..3) {
                    val radius = (.28f + i * .1f) * r
                    drawArc(gold.copy(alpha = .65f - i * .14f), -41f, 82f, false, magnet - Offset(radius, radius),
                        Size(radius * 2, radius * 2), style = Stroke(.012f * r, cap = StrokeCap.Round))
                }
                phone(center + Offset((.03f + .43f * ease) * r, 0f), .38f * r, gold, depth, line)
            }
            Lesson.Flat -> {
                // Project the glass and the side edge about the edge resting on the table.
                val angle = (1 - ease) * PI / 3
                val dx = .46f * kotlin.math.cos(angle).toFloat()
                val dy = .42f * kotlin.math.cos(angle).toFloat() + .82f * sin(angle).toFloat()
                fun point(x: Float, y: Float, down: Float = 0f) =
                    center + Offset((.23f - dx * y + x * .37f) * r, (.28f - dy * y - x * .125f + down) * r)
                fun outline(depth: Float) = Path().apply {
                    val vertices = listOf(point(-1f, 0f, depth), point(-1f, 1f, depth), point(1f, 1f, depth), point(1f, 0f, depth))
                    val first = vertices[0] * .9f + vertices.last() * .1f
                    moveTo(first.x, first.y)
                    vertices.forEachIndexed { index, corner ->
                        val exit = corner * .9f + vertices[(index + 1) % 4] * .1f
                        val next = corner * .1f + vertices[(index + 1) % 4] * .9f
                        quadraticTo(corner.x, corner.y, exit.x, exit.y)
                        lineTo(next.x, next.y)
                    }
                    close()
                }
                drawOval(gold.copy(alpha = .14f), center + Offset(-.63f * r, .17f * r), Size(1.26f * r, .36f * r))
                drawPath(outline(.07f), gold)
                drawPath(outline(0f), depth)
                drawPath(outline(0f), line, style = Stroke(.018f * r))
                drawCircle(gold, .023f * r, point(0f, .90f))
                drawLine(line, point(-.3f, .10f), point(.3f, .10f), .015f * r, StrokeCap.Round)
                val arrow = center + Offset(.39f * r, -.19f * r)
                drawLine(gold, arrow - Offset(0f, .35f * r), arrow, .024f * r, StrokeCap.Round)
                for (side in listOf(-1, 1)) drawLine(gold, arrow - Offset(side * .10f * r, .10f * r), arrow, .024f * r, StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.phone(at: Offset, half: Float, gold: Color, depth: Color, line: Color) {
    val w = half * .53f
    val h = half
    translate(at.x - w, at.y - h) {
        val shape = CornerRadius(w * .23f)
        val frame = Size(2 * w, 2 * h)
        drawRoundRect(depth, size = frame, cornerRadius = shape)
        drawRoundRect(line, size = frame, cornerRadius = shape, style = Stroke(.055f * half))
        drawCircle(gold, .055f * half, Offset(w, .14f * h))
        drawLine(gold, Offset(.7f * w, 1.83f * h), Offset(1.3f * w, 1.83f * h), .05f * half, StrokeCap.Round)
    }
}
