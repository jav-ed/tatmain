package com.example.quran.widget.design.drawing.paper

import android.graphics.Paint
import android.graphics.Typeface
import com.example.quran.feature.prayer.widget.PrayerWidgetState.Ready
import com.example.quran.feature.prayer.widget.WidgetNextPrayer
import com.example.quran.widget.appearance.PaperStyle
import com.example.quran.widget.appearance.TimetableLayout
import com.example.quran.widget.design.drawing.*
import kotlin.math.min

internal fun Page.printedPrayer(state: Ready, schedule: Boolean) {
    if (h < 96f) {
        paperAccent()
        strip(state.next)
        return
    }
    val list = schedule && when (look.layout) {
        TimetableLayout.List -> true
        TimetableLayout.Adaptive -> look.paper == PaperStyle.Meridian || h >= 357f ||
            w < 310f || scale > 1.18f || state.next.clock.length > 5
        else -> false
    }
    if (list && h < 320f) {
        twoColumns(state)
        return
    }
    val binding = look.paper == PaperStyle.Bookplate
    val foot = if (binding) 14f else 6f
    val head = when {
        !schedule -> h
        list -> h * .46f
        h >= 248f -> h * .58f
        else -> min(h * .73f, h - foot - 40f)
    }
    when (look.paper) {
        PaperStyle.Bookplate -> bookplate(state, head)
        PaperStyle.Olive -> oliveHeading(state, head)
        PaperStyle.Meridian -> {
            val showMeta = head >= 164f && w >= 275f && (look.place || look.date)
            val top = if (showMeta) 32f else 0f
            if (showMeta) meta(state, 20f)
            prayerDial(state.next, w, top, head-top)
        }
        PaperStyle.Plain -> error("Plain paper uses the standard prayer layout")
    }
    if (list) timetable(state.times, head + 4f, h-head-foot-4f)
    else if (schedule) grid(state.times, head, h-head-foot)
}

private fun Page.twoColumns(state: Ready) {
    val split = w * .56f
    val bound = look.paper == PaperStyle.Bookplate
    if (bound) binding(h/2, h, false)
    val pad = if (bound) 12f else 4f
    val header = look.place || look.date
    val top = pad + if (header) 32f else 0f
    val height = h-top-pad
    if (header) {
        meta(state, pad + 16f)
        line(20f, top, w-20, top, gold, alpha = 128)
    }
    line(split, top+10, split, h-pad-10, gold, alpha = 128)
    timetable(state.times, top+6, height-12, split)
    if (look.paper == PaperStyle.Meridian) {
        prayerDial(state.next, split, top, height)
    } else {
        val x = pad + 13f
        val room = split-x-12
        if (!bound) {
            canvas.save()
            canvas.translate(split-w-4, top)
            olive(room*.32f, height*.32f, corner = true)
            canvas.restore()
        }
        heading(state.next, x, top+height*(if (look.countdown) .19f else .27f), if (bound) room else room*.68f, min(25f,height*.19f))
        word(state.next.clock, x, top+height*(if (look.countdown) .52f else .65f), min(70f,height*.43f), room, ink, voice)
        remaining(state.next, x, top+height*.84f, room)
    }
}

private fun Page.prayerDial(next: WidgetNextPrayer, width: Float, top: Float, height: Float) {
    val radius = min(width*.436f, height*.64f)
    val x = width/2
    val y = top + height/2 + radius*.21f
    dial(x, y, radius)
    val withTime = look.countdown
    bilingual(next, x, y-radius*(if (withTime) .47f else .38f), radius*1.1f, radius*.22f)
    word(next.clock, x, y + radius*(if (withTime) -.066f else .11f), radius*.61f,
        radius*1.46f, ink, voice, Paint.Align.CENTER)
    remaining(next, x, y+radius*.36f, radius*1.34f, centered = true)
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
    word(next.arabic, left+latin+gap, y, size*.9f, arabic, gold, Typeface.DEFAULT)
}

private fun Page.bookplate(state: Ready, height: Float) {
    val header = w > 315f && height > 116f && details(state).isNotBlank()
    val y = height * .58f
    binding(y, height*.72f, true)
    val room = w*.68f
    val middle = if (header) w*.348f else room
    if (header) {
        val side = w*.30f - 25f
        if (look.place) word(placeLabel(state.place, side), 24f, height*.235f, 13f, side, quiet)
        if (look.date) word(state.date.lead, w-24, height*.235f, 13f, side, quiet, align = Paint.Align.RIGHT)
    }
    bilingual(state.next, w/2, height*.235f, middle, min(26f,height*.173f))
    center(state.next.clock, if (look.countdown) y else height*.63f, min(83f, height*.49f), room)
    if (look.countdown) {
        val baseline = height*.864f
        if (w >= 292f) {
            val side = w/2 - 65f
            line(w*.18f, baseline, side, baseline, gold, alpha = 130)
            line(w-side, baseline, w*.82f, baseline, gold, alpha = 130)
            dot(w*.17f, baseline, 1.7f, gold)
            dot(w*.83f, baseline, 1.7f, gold)
        }
        remaining(state.next, w/2, baseline, min(room, 130f), centered = true)
    }
}

private fun Page.oliveHeading(state: Ready, height: Float) {
    if (w < 248f) {
        val art = min(w*(if (state.next.heading == state.next.name) .47f else .29f), height*.49f)
        olive(art, height*.30f, corner = true)
        val room = w-28f
        word(state.next.heading, 14f, height*(if (look.countdown) .232f else .30f), min(23f,height*.16f), w-art-18, ink, voice)
        center(state.next.clock, height*(if (look.countdown) .54f else .63f), min(74f,height*.35f), room)
        remaining(state.next, w/2, height*.82f, room, centered = true)
        return
    }
    olive(w*.475f, height)
    val x = min(w*.056f, 25f)
    val room = w*.51f-x
    val meta = details(state, room+8)
    val top = if (meta.isNotBlank() && height>116f) height*.207f else 0f
    if (top > 0) word(meta, x, top*.58f, 13.6f, room+8, quiet)
    val band = height-top
    heading(state.next, x, top+band*.16f, room, min(29f, band*.216f))
    word(state.next.clock, x-2, top+band*(if (look.countdown) .535f else .62f),
        min(84f,band*.55f), room, ink, voice)
    remaining(state.next, x, top+band*.85f, room)
}
