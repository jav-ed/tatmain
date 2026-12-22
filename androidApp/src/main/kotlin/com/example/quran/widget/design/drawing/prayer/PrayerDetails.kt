package com.example.quran.widget.design.drawing.prayer

import android.graphics.Paint
import android.text.TextPaint
import android.text.TextUtils
import com.example.quran.core.time.TimeText
import com.example.quran.feature.prayer.widget.PrayerWidgetState.Ready
import com.example.quran.feature.prayer.widget.WidgetNextPrayer
import com.example.quran.widget.design.drawing.Countdown
import com.example.quran.widget.design.drawing.CAPITAL
import com.example.quran.widget.design.drawing.Page
import kotlin.math.min

// The small texts beside the prayer: the time left, the date and, when the reader wants it, the place.

/** The time left, ticking on the launcher. [size] is given where it stands in a layout of its own scale. */
internal fun Page.remaining(next: WidgetNextPrayer, x: Float, y: Float, room: Float, centered: Boolean = false, size: Float = min(15f, h*.256f)) {
    if (!look.countdown) return
    // The launcher writes it in the system's font, which is up to 5.4 times as wide as it is high ("in 10:44:35").
    val fitted = min(size * min(scale, SMALL_GROWTH), room / 5.4f)
    if (live) {
        timer = Countdown(x,y,room,fitted,centered,coming,next.utcSeconds)
    } else {
        val left = next.utcSeconds - System.currentTimeMillis()/1000
        if (left>0) word(TimeText.timeLeftText(left),x,y,fitted,room,coming,type.sans,
            if (centered) Paint.Align.CENTER else Paint.Align.LEFT,grow=1f)
    }
}

/** The place, when the reader switched it on and it has a name of its own. */
internal fun Page.placeOf(state: Ready): String? = state.place.takeIf { look.place }

// Only the place may be shortened. The spoken description always has the full name.
internal fun Page.placeLabel(place: String, room: Float): String {
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = type.sans; textSize = 12f * min(scale, SMALL_GROWTH) }
    return TextUtils.ellipsize(place, paint, room, TextUtils.TruncateAt.END).toString()
}

/** The place and the date in one centred line, or the date alone. */
internal fun Page.details(state: Ready, room: Float): String {
    val place = placeOf(state)
    if (place == null) return if (look.date) state.shortDate else ""
    if (!look.date) return placeLabel(place, room)
    val suffix = "  ·  " + state.shortDate
    val space = room - width(suffix, 13f)
    return if (space >= 44f) placeLabel(place, space) + suffix else state.shortDate
}

/** The line above everything, only for a reader who wants the place: the place left, the date right. */
internal fun Page.meta(state: Ready, place: String, y: Float) {
    val room = if (look.date) w*.43f else w-42
    word(placeLabel(place, room),20f,y,13.4f,room,quiet,like = CAPITAL)
    if (look.date) word(state.date.lead,w-20,y,13.4f,w*.42f,quiet,align=Paint.Align.RIGHT,like = CAPITAL)
}

private class Foot(val clock: Float, val date: Float)

private fun Page.footWidths(state: Ready) = Foot(
    clock = if (look.countdown) FOOT * min(scale, SMALL_GROWTH) * 5.4f else 0f,
    date = width(state.shortDate, FOOT, grow = SMALL_GROWTH),
)

/**
 * The time left with the date beside it (owner, 2026-12-22: the date needs no line of its own). The date ends at [right] where a column ends there ([flush]), else it
 * follows the time left. A long month that does not fit goes under it, or is left out where there is no line for it ([stacked]).
 */
internal fun Page.foot(state: Ready, x: Float, y: Float, right: Float, flush: Boolean = false, stacked: Boolean = true) {
    val room = right - x
    if (!look.date || placeOf(state) != null) return remaining(state.next, x, y, room)
    val widths = footWidths(state)
    if (widths.clock == 0f) {
        word(state.shortDate, x, y, FOOT, room, gold, like = CAPITAL, grow = SMALL_GROWTH)
        return
    }
    if (widths.clock + FOOT_GAP + widths.date <= room) {
        remaining(state.next, x, y, widths.clock)
        if (flush) word(state.shortDate, right, y, FOOT, widths.date, gold, align = Paint.Align.RIGHT, like = CAPITAL, grow = SMALL_GROWTH)
        else word(state.shortDate, x + widths.clock + FOOT_GAP, y, FOOT, widths.date, gold, like = CAPITAL, grow = SMALL_GROWTH)
        return
    }
    if (!stacked) return remaining(state.next, x, y, room)
    remaining(state.next, x, y - FOOT*.72f, room)
    word(state.shortDate, x, y + FOOT*.72f, FOOT, room, gold, like = CAPITAL, grow = SMALL_GROWTH)
}

/** [foot] around the middle of the card, with a dot between the two, or the date under the time left where both do not fit. Returns the width it takes. */
internal fun Page.centredFoot(state: Ready, x: Float, y: Float, room: Float): Float {
    val widths = footWidths(state)
    val both = widths.clock + 2*FOOT_GAP + widths.date
    val dated = look.date && placeOf(state) == null
    if (!dated) {
        val alone = min(room, widths.clock)
        if (look.countdown) remaining(state.next, x, y, alone, centered = true)
        return alone
    }
    if (look.countdown && both > room) {
        remaining(state.next, x, y - FOOT*.72f, room, centered = true)
        word(state.shortDate, x, y + FOOT*.72f, FOOT, room, gold, align = Paint.Align.CENTER, like = CAPITAL, grow = SMALL_GROWTH)
        return room
    }
    if (!look.countdown) return word(state.shortDate, x, y, FOOT, room, gold, align = Paint.Align.CENTER, like = CAPITAL, grow = SMALL_GROWTH)
    val left = x - both/2
    remaining(state.next, left + widths.clock/2, y, widths.clock, centered = true)
    dot(left + widths.clock + FOOT_GAP, y, 1.5f, gold)
    word(state.shortDate, left + widths.clock + 2*FOOT_GAP, y, FOOT, widths.date, gold, like = CAPITAL, grow = SMALL_GROWTH)
    return both
}

private const val FOOT = 14.4f
private const val FOOT_GAP = 14f
private const val SMALL_GROWTH = 1.15f
