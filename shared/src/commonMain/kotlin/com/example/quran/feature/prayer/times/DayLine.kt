package com.example.quran.feature.prayer.times

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.model.Prayer

/**
 * The day as one flat line from midnight to midnight: a tick where each of the six times stands and a dot where the day is now, so the reader sees how far to the next one. It is a picture of the times
 * listed under it and says nothing of its own, so a screen reader passes it. It runs the way the reader reads.
 */
@Composable
internal fun DayLine(outlook: PrayerOutlook.Ready, ink: Color, modifier: Modifier = Modifier) {
    val fajr = outlook.timeOf(Prayer.FAJR)
    val now = (fajr.secondOfDay + (outlook.nowUtcSeconds - fajr.utcSeconds)).mod(DAY_SECONDS.toLong()) / DAY_SECONDS.toFloat()
    val ticks = outlook.times.map { it.secondOfDay / DAY_SECONDS.toFloat() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.fillMaxWidth().height(HEIGHT)) {
        fun x(share: Float) = (if (rtl) 1f - share else share) * size.width
        val middle = size.height / 2
        drawLine(ink.copy(alpha = ink.alpha * LINE_ALPHA), Offset(0f, middle), Offset(size.width, middle), LINE.toPx())
        ticks.forEach { drawLine(ink, Offset(x(it), middle - TICK.toPx() / 2), Offset(x(it), middle + TICK.toPx() / 2), LINE.toPx()) }
        drawCircle(ink, DOT.toPx() / 2, Offset(x(now).coerceIn(DOT.toPx() / 2, size.width - DOT.toPx() / 2), middle))
    }
}

private const val DAY_SECONDS = 86_400
private const val LINE_ALPHA = 0.7f
private val HEIGHT = 12.dp
private val LINE = 1.dp
private val TICK = 8.dp
private val DOT = 9.dp
