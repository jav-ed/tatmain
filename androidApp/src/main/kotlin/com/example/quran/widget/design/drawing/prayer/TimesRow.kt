package com.example.quran.widget.design.drawing.prayer

import android.graphics.Paint
import com.example.quran.feature.prayer.widget.PrayerWidgetState.Ready
import com.example.quran.feature.prayer.widget.WidgetTime
import com.example.quran.widget.appearance.PaperStyle
import com.example.quran.widget.design.drawing.CAPITAL
import com.example.quran.widget.design.drawing.FIGURE
import com.example.quran.widget.design.drawing.Page
import kotlin.math.min

internal fun Page.tone(time: WidgetTime) = when { time.next -> coming; time.passed -> quiet; else -> ink }

private class Columns(page: Page) {
    val margin = if (page.look.printedPaper && page.look.paper == PaperStyle.Bookplate) 13f else 8f
    val width = (page.w - 2 * margin) / 6
    fun middle(index: Int) = margin + width * (index + .5f)
}

/** Strips too low for the line: the names and the times as large as they fit. */
internal fun Page.timesRow(state: Ready) {
    val times = state.comingTimes
    val columns = Columns(this)
    val name = fitting(times.map { it.name }, min(14f, h * .215f), columns.width - 5, type.sans)
    val clock = fitting(times.map { it.clock }, min(22f, h * .335f), columns.width - 7, voice)
    times.forEachIndexed { i, time ->
        val x = columns.middle(i)
        word(time.name, x, h * .32f, name, columns.width, tone(time), type.sans, Paint.Align.CENTER, time.next, like = CAPITAL)
        word(time.clock, x, h * .665f, clock, columns.width, tone(time), voice, Paint.Align.CENTER, time.next, like = FIGURE)
    }
}

/** The six times along the thread of the day, with the time left under the next one. */
internal fun Page.timesOnThread(state: Ready) {
    val times = state.comingTimes
    val columns = Columns(this)
    val size = min(h / 93.44f, 1.25f)
    // Without the time left the other three lines move to the middle.
    val top = h / 2 - (if (look.countdown) 46.7f else 39f) * size
    val line = top + 43f * size
    val name = fitting(times.map { it.name }, 13f * size, columns.width - 5, type.sans)
    val clock = fitting(times.map { it.clock }, 20f * size, columns.width - 7, voice)

    // It begins at the edge, so that the way to Fajr has room before the first time.
    val start = columns.margin + 5f
    dayThread(state, start, w - start, line, size, stop = columns::middle)
    times.forEachIndexed { i, time ->
        val x = columns.middle(i)
        word(time.clock, x, top + 23f * size, clock, columns.width, tone(time), voice, Paint.Align.CENTER, time.next, like = FIGURE)
        word(time.name, x, top + 60f * size, name, columns.width, tone(time), type.sans, Paint.Align.CENTER, time.next, like = CAPITAL)
        // The columns beside it are empty on this line, so the seconds may be a little wider than their own.
        if (time.next) remaining(state.next, x, top + 76.5f * size, min(columns.width * 1.3f, 2 * min(x, w - x) - 8), centered = true, size = 11.6f * size)
    }
}
