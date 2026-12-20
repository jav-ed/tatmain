package com.example.quran.feature.prayer.qibla

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.marks.MarkKind
import com.example.quran.core.design.marks.drawMark
import com.example.quran.core.design.marks.markOf
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.*

@Composable
internal fun KaabaSeal() {
    val ink = QuranTheme.colors
    val mark = remember { markOf(MarkKind.Kaaba) }
    Canvas(Modifier.size(if (isLargeText()) 72.dp else 108.dp)) {
        drawCircle(ink.ornament.copy(alpha = .55f), style = Stroke(1.dp.toPx()))
        drawCircle(ink.heroDeep, size.minDimension * .46f)
        inset(size.minDimension * .19f) {
            translate(top = -size.height * .12f) { drawMark(mark, ink.heroDeep, ink.heroOrnament) }
        }
    }
}

/** The index stays with the top edge of the display. Letters orbit the dial but always read upright. */
@Composable
internal fun QiblaDial(heading: Double?, turn: Double?, aligned: Boolean) {
    val ink = QuranTheme.colors
    val sea = ink.heroDeep
    val gold = ink.heroOrnament
    val label = QuranTheme.typography.entry.copy(fontSize = 17.sp, lineHeight = 19.sp)
    val measure = rememberTextMeasurer()
    val letters = remember(measure, label, ink) {
        listOf("N", "E", "S", "W").map { measure.measure(it, label.copy(color = if (it == "N") gold else ink.onHero)) }
    }
    val mark = remember { markOf(MarkKind.Kaaba) }
    Box(Modifier.widthIn(max = 322.dp).fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
        if (turn == null) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.width / 2
                for (i in 0 until 72) {
                    val length = if (i % 6 == 0) .08f else .026f
                    drawLine(ink.ornament.copy(alpha = .64f), polar(i * 5f, .89f*r), polar(i * 5f, (.89f-length)*r), 1.dp.toPx())
                }
                drawCircle(ink.ornament.copy(alpha = .38f), r * .93f, style = Stroke(.8.dp.toPx()))
                drawCircle(ink.ornament.copy(alpha = .20f), r * .59f, style = Stroke(.8.dp.toPx()))
            }
            KaabaSeal()
            return@Box
        }
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val north = -(heading ?: 0.0).toFloat()
            val fine = .8.dp.toPx()
            drawCircle(ink.ornament.copy(alpha = .7f), r * .967f, style = Stroke(fine))
            drawCircle(Brush.radialGradient(listOf(ink.hero, sea), radius = r), r * .938f)
            drawCircle(gold.copy(alpha = .55f), r * .909f, style = Stroke(fine))
            drawCircle(gold.copy(alpha = .4f), r * .60f, style = Stroke(fine))
            rotate(north) {
                for (i in 0 until 120) {
                    val major = i % 10 == 0
                    val length = if (major) .085f else if (i % 5 == 0) .06f else .029f
                    val tone = if (major) gold else ink.onHero.copy(alpha = .48f)
                    drawLine(tone, polar(i * 3f, .877f*r), polar(i * 3f, (.877f-length)*r), if (major) fine*2 else fine)
                }
                for (i in 0 until 12) {
                    val a = 30f*i
                    drawLine(gold.copy(alpha = .19f), polar(a, .20f*r), polar(a, .58f*r), fine)
                    if (i % 3 != 0) drawCircle(gold, .011f*r, polar(a, .70f*r))
                }
            }
            letters.forEachIndexed { index, text ->
                val at = polar(north + index * 90f, r * .70f)
                drawText(text, topLeft = at - Offset(text.size.width / 2f, text.size.height / 2f))
            }
            if (heading != null) {
                val sweep = turn.toFloat()
                val track = .965f*r
                drawArc(ink.accent, -90f, sweep, false, center - Offset(track, track), Size(2*track, 2*track), style = Stroke(2.5.dp.toPx()))
                if (!aligned) drawCircle(ink.accent, .025f*r, polar(sweep, track))
                drawPath(Path().apply {
                    moveTo(r * .954f, 0f)
                    lineTo(r * 1.046f, 0f)
                    lineTo(r, r * .084f)
                    close()
                }, if (aligned) ink.accent else ink.ornament)
            }
            rotate(turn.toFloat()) {
                needle(r, gold, sea)
            }
            drawCircle(sea, r * .219f)
            drawCircle(gold, r * .218f, style = Stroke(fine))
            drawCircle(gold.copy(alpha = .35f), r * .193f, style = Stroke(fine))
        }
        Canvas(Modifier.fillMaxSize(.165f)) { translate(top = -size.height * .12f) { drawMark(mark, sea, gold) } }
    }
}

private fun DrawScope.polar(degrees: Float, distance: Float): Offset {
    val angle = degrees * PI / 180
    return center + Offset(sin(angle).toFloat(), -cos(angle).toFloat()) * distance
}

private fun DrawScope.needle(r: Float, gold: Color, sea: Color) {
    for (side in listOf(-1f, 1f)) {
        val tone = if (side < 0) lerp(gold, Color.White, .38f) else lerp(gold, sea, .17f)
        drawPath(Path().apply {
            moveTo(r, .398f*r)
            lineTo(r + side * .10f*r, .82f*r)
            lineTo(r, r)
            close()
        }, tone)
        drawPath(Path().apply {
            moveTo(r, 1.50f*r)
            lineTo(r + side * .065f*r, 1.18f*r)
            lineTo(r, r)
            close()
        }, lerp(sea, tone, .42f))
    }
}
