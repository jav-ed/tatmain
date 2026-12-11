package com.example.quran.feature.prayer.times

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.schedule.PrayerOutlook

// The drawing is made on a board of 380 by 132 and scaled to the width the page gives it: the arc leaves the horizon at 14, tops out at 40 and comes back at 366.
private const val BOARD_WIDTH = 380f
private const val BOARD_HEIGHT = 132f
private const val ARC_LEFT = 14f
private const val ARC_RIGHT = 366f
private const val HORIZON = 118f
private const val ARC_RISE = 312f
private const val STEPS = 64
private const val MAX_CROP_TOP = 24f

/**
 * The day as one quiet arc from Fajr to Isha under the next prayer: a dot at every prayer, the next one in the accent, the way lived so far as a solid line and the way to come
 * dotted, and a gold sun where the time is now (none before Fajr and after Isha, the night). It is the one picture of the page and it only repeats what the rows say, so it has
 * no words of its own. The arc is the same on every day: its height is a drawing, the dots are placed by the true time between Fajr and Isha ([SunArcMarks]).
 */
@Composable
fun SunArc(outlook: PrayerOutlook.Ready, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    DayArc(remember(outlook) { SunArcMarks.of(outlook) }, line = colors.ornament, hole = colors.background, accent = colors.accent, modifier)
}

/**
 * The arc of a day drawn from [marks] in the colors it is given: the line and the dots in [line], the inside of a dot that is not the next in [hole] (the color of what lies behind the
 * arc, so the dot looks hollow) and the next prayer in [accent]. The page draws it in the colors of the theme, the empty page of the prayer times in the gold of its deep card.
 * [cropTop] leaves that much of the empty board above the arc out of the picture, in board units: the arc tops out at 40, and the sun's halo needs the rest, so no more than
 * [MAX_CROP_TOP] can go. A card that wants the arc close under its words crops, the home overview keeps the whole board.
 */
@Composable
fun DayArc(marks: SunArcMarks, line: Color, hole: Color, accent: Color, modifier: Modifier = Modifier, cropTop: Float = 0f) {
    require(cropTop in 0f..MAX_CROP_TOP) { "The arc can leave out at most $MAX_CROP_TOP board units above it, or the halo of the sun is cut, and $cropTop was asked" }
    Canvas(modifier.fillMaxWidth().aspectRatio(BOARD_WIDTH / (BOARD_HEIGHT - cropTop))) {
        val scale = size.width / BOARD_WIDTH
        // The day is a line of time like a bar of progress, so it runs from the right in a mirrored layout: Fajr at the start side, Isha at the end side.
        val mirrored = layoutDirection == LayoutDirection.Rtl
        fun point(share: Float): Offset {
            val x = ARC_LEFT + (ARC_RIGHT - ARC_LEFT) * share
            return Offset((if (mirrored) BOARD_WIDTH - x else x) * scale, (HORIZON - cropTop - ARC_RISE * share * (1 - share)) * scale)
        }
        fun arcUpTo(share: Float) = Path().apply {
            val steps = (STEPS * share).toInt().coerceAtLeast(1)
            moveTo(point(0f).x, point(0f).y)
            for (i in 1..steps) point(share * i / steps).let { lineTo(it.x, it.y) }
        }

        drawLine(line.copy(alpha = .35f), Offset(2 * scale, (HORIZON - cropTop) * scale), Offset((BOARD_WIDTH - 2) * scale, (HORIZON - cropTop) * scale), strokeWidth = 1.dp.toPx())
        // The way to come: dots, drawn along the whole arc and covered by the solid line where it has been lived.
        drawPath(arcUpTo(1f), line.copy(alpha = .45f), style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.dp.toPx(), 5.dp.toPx()))))
        val lived = if (marks.passed) 1f else marks.now
        if (lived != null && lived > 0f) drawPath(arcUpTo(lived), line, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))

        marks.prayers.forEach { mark ->
            val center = point(mark.share)
            if (mark.prayer == marks.next) {
                drawCircle(accent, 5.dp.toPx(), center)
            } else {
                drawCircle(hole, 3.5.dp.toPx(), center)
                drawCircle(line, 3.5.dp.toPx(), center, style = Stroke(1.5.dp.toPx()))
            }
        }
        marks.now?.let { drawSun(point(it), line) }
    }
}

// A gold dot with a soft halo.
private fun DrawScope.drawSun(center: Offset, gold: Color) {
    drawCircle(gold.copy(alpha = .16f), 15.dp.toPx(), center)
    drawCircle(gold, 7.5.dp.toPx(), center)
}
