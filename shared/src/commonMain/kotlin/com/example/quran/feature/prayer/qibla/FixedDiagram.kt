package com.example.quran.feature.prayer.qibla

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.marks.MarkKind
import com.example.quran.core.design.marks.drawMark
import com.example.quran.core.design.marks.markOf
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.Words
import com.example.quran.core.language.words.PrayerQiblaText
import kotlin.math.roundToInt

private val directions get() = listOf(PrayerQiblaText.north, PrayerQiblaText.northeast, PrayerQiblaText.east, PrayerQiblaText.southeast, PrayerQiblaText.south, PrayerQiblaText.southwest, PrayerQiblaText.west, PrayerQiblaText.northwest)

internal fun directionName(degrees: Double): String = directions[(degrees / 45).roundToInt() % directions.size]

// No screen-relative index or needle. The endpoint stays inside the lettering even on a cardinal bearing.
@Composable
internal fun FixedDiagram(degrees: Double) {
    val ink = QuranTheme.colors
    val gold = ink.heroOrnament
    val mark = remember { markOf(MarkKind.Kaaba) }
    val measure = rememberTextMeasurer()
    val label = QuranTheme.typography.entry.copy(fontSize = 17.sp, lineHeight = 19.sp)
    val letters = remember(measure, label, ink, Words.language) {
        PrayerQiblaText.letters.split(' ').mapIndexed { i, letter -> measure.measure(letter, label.copy(color = if (i == 0) gold else ink.onHero)) }
    }
    Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
        val r = size.minDimension / 2f
        val fine = .8.dp.toPx()
        drawCircle(ink.ornament.copy(alpha = .7f), r * .967f, style = Stroke(fine))
        drawCircle(Brush.radialGradient(listOf(ink.hero, ink.heroDeep), radius = r), r * .938f)
        drawCircle(gold.copy(alpha = .55f), r * .909f, style = Stroke(fine))
        clipPath(Path().apply { addOval(Rect(center, .9f * r)) }) {
            for (i in -4..4) {
                val at = r + .185f * r * i
                val color = gold.copy(alpha = if (i == 0) .5f else .14f)
                drawLine(color, Offset(at, 0f), Offset(at, size.height), fine)
                drawLine(color, Offset(0f, at), Offset(size.width, at), fine)
            }
        }
        drawCircle(gold.copy(alpha = .4f), r * .53f, style = Stroke(fine))
        // Keep the north cue separate from the Kaaba marker, including for a bearing of zero.
        drawPath(Path().apply {
            moveTo(r, r * .014f)
            lineTo(r * 1.045f, r * .106f)
            lineTo(r, r * .084f)
            lineTo(r * .955f, r * .106f)
            close()
        }, gold)
        letters.forEachIndexed { index, text ->
            val at = polar(index * 90f, r * .79f)
            if (index == 0) drawCircle(ink.heroDeep, r * .091f, at)
            val scale = minOf(1f, r * .18f / maxOf(text.size.width, text.size.height))
            scale(scale, scale, at) { drawText(text, topLeft = at - Offset(text.size.width / 2f, text.size.height / 2f)) }
        }
        val end = polar(degrees.toFloat(), .53f * r)
        drawLine(gold, center, end, .016f * r, pathEffect = PathEffect.dashPathEffect(floatArrayOf(.05f * r, .028f * r)))
        drawCircle(ink.heroDeep, .075f * r)
        drawCircle(ink.accent, .052f * r)
        drawCircle(ink.onHero, .052f * r, style = Stroke(fine))
        drawCircle(ink.heroDeep, .156f * r, end)
        drawCircle(gold, .156f * r, end, style = Stroke(fine))
        val half = .121f * r
        inset(end.x - half, end.y - half, size.width - end.x - half, size.height - end.y - half) {
            translate(top = -size.height * .12f) { drawMark(mark, ink.heroDeep, gold) }
        }
    }
}

/** Until there is a usable place, the seal has no cardinal points or suggestion of a bearing. */
@Composable
internal fun LocationSeal() {
    val ink = QuranTheme.colors
    Box(Modifier.size(if (isLargeText()) 132.dp else 192.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            for (j in 0..2) drawCircle(ink.ornament.copy(alpha = .6f - j * .16f), r * (.73f + .12f * j), style = Stroke(.8.dp.toPx()))
            for (j in 0..35) drawCircle(ink.ornament, if (j % 9 == 0) .025f * r else .01f * r, polar(j * 10f, r * .85f))
        }
        KaabaSeal()
    }
}
