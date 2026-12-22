package com.example.quran.widget.design.drawing.prayer

import android.graphics.Paint
import android.graphics.Typeface
import com.example.quran.feature.prayer.widget.PrayerWidgetState.Ready
import com.example.quran.feature.prayer.widget.WidgetNextPrayer
import com.example.quran.widget.appearance.PaperStyle
import com.example.quran.widget.design.drawing.CAPITAL
import com.example.quran.widget.design.drawing.Page
import com.example.quran.widget.design.drawing.paper.binding
import com.example.quran.widget.design.drawing.paper.dial
import com.example.quran.widget.design.drawing.paper.olive
import com.example.quran.widget.design.drawing.paper.paperAccent
import kotlin.math.min

/** The layouts with a heading, in the three printed papers. The faces that hold only the times need no picture and are shared by every design. */
internal fun Page.printedPrayer(state: Ready, layout: PrayerLayout) {
    if (layout == PrayerLayout.Line) {
        paperAccent()
        return strip(state)
    }
    if (layout == PrayerLayout.Beside) return twoColumns(state)
    val list = layout == PrayerLayout.Below
    val foot = if (look.paper == PaperStyle.Bookplate) 14f else 6f
    val head = when {
        layout == PrayerLayout.Focus -> h
        list -> h * .46f
        h >= 248f -> h * .58f
        else -> min(h * .73f, h - foot - 40f)
    }
    when (look.paper) {
        PaperStyle.Bookplate -> bookplate(state, head)
        PaperStyle.Olive -> oliveHeading(state, head)
        PaperStyle.Meridian -> meridian(state, head)
        PaperStyle.Plain -> error("Plain paper uses the standard prayer layout")
    }
    if (list) timetable(state, head + 4f, h-head-foot-4f)
    else if (layout == PrayerLayout.Grid) grid(state, head, h-head-foot)
}

private fun Page.meridian(state: Ready, height: Float) {
    val place = placeOf(state).takeIf { height >= 164f && w >= 275f }
    val top = if (place != null) 32f else 0f
    if (place != null) meta(state, place, 20f)
    val dated = prayerDial(state, w, top, height-top)
    // The dial fills the height here, so the date takes the free corner beside it.
    if (!dated && w >= 275f && look.date && placeOf(state) == null) {
        word(state.shortDate, w-22, 24f, 13.4f, w*.24f, gold, align = Paint.Align.RIGHT, like = CAPITAL)
    }
}

private fun Page.twoColumns(state: Ready) {
    val split = w * .56f
    val bound = look.paper == PaperStyle.Bookplate
    if (bound) binding(h/2, h, false)
    val pad = if (bound) 12f else 4f
    val place = placeOf(state)
    val top = pad + if (place != null) 32f else 0f
    val height = h-top-pad
    if (place != null) {
        meta(state, place, pad + 16f)
        line(20f, top, w-20, top, gold, alpha = 128)
    }
    timetable(state, top+6, height-12, split)
    if (look.paper == PaperStyle.Meridian) {
        prayerDial(state, split, top, height)
    } else {
        val x = if (bound) 27f else 23f
        val room = split-x-12
        val foot = look.countdown || look.date
        heading(state.next, x, top+height*(if (foot) .19f else .27f), room, min(25f,height*.19f))
        word(state.next.clock, x-1, top+height*(if (foot) .51f else .65f), min(70f,height*.42f), room, ink, voice)
        foot(state, x, top+height*.825f, split-16, flush = true)
    }
}

/** Returns whether the date found its place under the time left, inside the open end of the dial. */
private fun Page.prayerDial(state: Ready, width: Float, top: Float, height: Float): Boolean {
    val next = state.next
    val radius = min(width*.436f, height*.64f)
    val x = width/2
    val y = top + height/2 + radius*.21f
    // The sun is on its way to the prayer the dial names, as the dot is on the thread.
    dial(x, y, radius, state.progress.prayerShare)
    stepAt = state.nowUtcSeconds + state.progress.stepSeconds
    val withTime = look.countdown
    bilingual(next, x, y-radius*(if (withTime) .47f else .38f), radius*1.1f, radius*.22f)
    word(next.clock, x, y + radius*(if (withTime) -.066f else .11f), radius*.61f,
        radius*1.46f, ink, voice, Paint.Align.CENTER)
    remaining(next, x, y+radius*.36f, radius*1.34f, centered = true)
    val line = y+radius*(if (withTime) .64f else .5f)
    val dated = look.date && placeOf(state) == null && line+8 <= top+height
    if (dated) word(state.shortDate, x, line, min(13.4f, radius*.16f), radius*1.3f, gold, align = Paint.Align.CENTER, like = CAPITAL)
    return dated
}

private fun Page.bilingual(next: WidgetNextPrayer, x: Float, y: Float, room: Float, size: Float) {
    if (!look.arabic || next.heading != next.name || room < 91f) {
        word(next.heading, x, y, size, room, ink, voice, Paint.Align.CENTER)
        return
    }
    val gap = min(10f, room*.08f)
    val names = room-gap
    val metrics = Paint(Paint.ANTI_ALIAS_FLAG)
    metrics.typeface = voice
    metrics.textSize = size * min(scale, 1.18f)
    val latin = min(metrics.measureText(next.heading), names*.60f)
    metrics.typeface = Typeface.DEFAULT
    metrics.textSize *= .9f
    val arabic = min(metrics.measureText(next.arabic), names-latin)
    val left = x - (latin+gap+arabic)/2
    word(next.heading, left, y, size, latin, ink, voice)
    word(next.arabic, left+latin+gap, y, size*.9f, arabic, coming, Typeface.DEFAULT)
}

private fun Page.bookplate(state: Ready, height: Float) {
    val place = placeOf(state).takeIf { w > 315f && height > 116f }
    val y = height * (if (w >= WIDE) .58f else .53f)
    // On a narrow card the flowers of the binding would touch the clock.
    binding(y, height*.72f, w >= WIDE)
    val room = w*.68f
    val middle = if (place != null) w*.348f else room
    if (place != null) {
        val side = w*.30f - 25f
        word(placeLabel(place, side), 24f, height*.235f, 13f, side, quiet)
        if (look.date) word(state.date.lead, w-24, height*.235f, 13f, side, quiet, align = Paint.Align.RIGHT)
    }
    bilingual(state.next, w/2, height*.235f, middle, min(26f,height*.173f))
    center(state.next.clock, if (look.countdown || look.date) y else height*.63f, min(83f, height*.49f), room)
    if (!look.countdown && !look.date) return
    val baseline = height*(if (w >= WIDE) .864f else .80f)
    val used = centredFoot(state, w/2, baseline, room)
    // Short rules lead to the line from both sides where it leaves them room.
    val end = w/2 - used/2 - 14f
    val start = w*.18f
    if (w >= 292f && end - start >= 12f) {
        line(start, baseline, end, baseline, gold, alpha = 130)
        line(w-end, baseline, w-start, baseline, gold, alpha = 130)
        dot(start - 4f, baseline, 1.7f, gold)
        dot(w-start + 4f, baseline, 1.7f, gold)
    }
}

private fun Page.oliveHeading(state: Ready, height: Float) {
    if (w < WIDE) {
        // "Fajr tomorrow" needs the full width, so the sprig stays away in the evening.
        val short = state.next.heading == state.next.name
        val art = if (short) min(w*.47f, height*.49f) else 16f
        if (short) olive(art, height*.30f, corner = true)
        val x = 20f
        val foot = look.countdown || look.date
        word(state.next.heading, x, height*(if (foot) .225f else .30f), min(23f,height*.16f), w-art-x-4, ink, voice, like = CAPITAL)
        word(state.next.clock, x-2, height*(if (foot) .515f else .63f), min(74f,height*.35f), w-2*x+4, ink, voice)
        foot(state, x, height*.81f, w-x)
        return
    }
    olive(w*.475f, height)
    val x = min(w*.056f, 25f)
    val room = w*.51f-x
    val place = placeOf(state).takeIf { height>116f }
    val top = if (place != null) height*.207f else 0f
    if (place != null) word(details(state, room+8), x, top*.58f, 13.6f, room+8, quiet)
    val band = height-top
    heading(state.next, x, top+band*.18f, room, min(29f, band*.216f))
    word(state.next.clock, x-2, top+band*(if (look.countdown || look.date) .52f else .62f),
        min(84f,band*.5f), room, ink, voice)
    foot(state, x, top+band*.855f, w*.56f)
}
