package com.example.quran.widget.design.drawing.prayer

import com.example.quran.feature.prayer.widget.PrayerWidgetState.Ready
import com.example.quran.widget.design.drawing.Page

/**
 * The day as a thread through its six times (owner, 2026-12-22), across a row or, [upright], beside a list. [stop] says where each time stands along it.
 *
 * Only the line shows how far the day has come: it runs in gold through the filled circles of the times that have come in, and ends short of the next circle until
 * that time is there. A mark on the next prayer, or a line that touched it, read as if it had already come in. The launcher shows a still picture, so the page asks
 * to be drawn again after each step ([Page.stepAt]).
 */
internal fun Page.dayThread(state: Ready, start: Float, end: Float, across: Float, size: Float, upright: Boolean = false, stop: (Int) -> Float) {
    fun stretch(to: Float, color: Int, width: Float, alpha: Int = 255) =
        if (upright) line(across, start, across, to, color, width * size, alpha) else line(start, across, to, across, color, width * size, alpha)
    fun disc(along: Float, radius: Float, color: Int) = if (upright) dot(across, along, radius * size, color) else dot(along, across, radius * size, color)
    fun ring(along: Float, radius: Float, width: Float, color: Int) {
        disc(along, radius, color)
        disc(along, radius - width, inks.ground)
    }

    val progress = state.progress
    val from = if (progress.reached < 0) start else stop(progress.reached)
    val here = from + (stop(progress.reached + 1) - (NEXT + GAP) * size - from) * progress.share
    stretch(end, quiet, 1f, alpha = 92)
    stretch(here, gold, 2.4f)
    // Sunrise lies on the way to Dhuhr and is no prayer, so the green circle can stand further ahead than the next stop.
    state.comingTimes.forEachIndexed { i, time ->
        when {
            time.next -> ring(stop(i), NEXT, 1.6f, coming)
            i <= progress.reached -> disc(stop(i), TIME, gold)
            else -> ring(stop(i), TIME, 1.1f, quiet)
        }
    }
    stepAt = state.nowUtcSeconds + progress.stepSeconds
}

private const val TIME = 3.6f
private const val NEXT = 4.6f
// Half an hour before Fajr is close on a line as long as the night, and must still look like a way to go.
private const val GAP = 7f
