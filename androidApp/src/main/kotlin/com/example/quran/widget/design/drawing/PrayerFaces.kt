package com.example.quran.widget.design.drawing

import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import com.example.quran.core.time.TimeText
import com.example.quran.feature.prayer.widget.PrayerWidgetState
import com.example.quran.feature.prayer.widget.WidgetNextPrayer
import com.example.quran.widget.appearance.TimetableLayout
import com.example.quran.widget.appearance.Treatment
import com.example.quran.widget.design.drawing.paper.*
import kotlin.math.min

internal fun Page.prayer(state: PrayerWidgetState, nextOnly: Boolean): String {
    if (state !is PrayerWidgetState.Ready) {
        val (title,message) = when (state) {
            is PrayerWidgetState.Ask -> state.title to state.words
            is PrayerWidgetState.Quiet -> state.place to state.words
        }
        if (look.printedPaper) paperAccent()
        val room = if (look.treatment == Treatment.Arch) w*.66f else w-28
        if (h>84) center(placeLabel(title, room),h*.42f,14f,room,gold,type.sans)
        center(message,if(h>84) h*.64f else h/2,min(26f,h*.31f),room)
        return "$title. $message"
    }
    val next = state.next
    val schedule = !nextOnly && look.layout != TimetableLayout.Focus && w>=248 && h>=154 && scale<=1.65f
    val arch = look.treatment == Treatment.Arch
    val list = schedule && (look.layout == TimetableLayout.List ||
        (look.layout == TimetableLayout.Adaptive && (h>=357 || look.treatment == Treatment.Paper || w<310 || scale>1.18f || next.clock.length>5)))
    when {
        look.printedPaper -> printedPrayer(state, schedule)
        h<96 -> strip(next)
        !schedule -> focus(state)
        list && h>=320 -> {
            val bottom = h*.465f
            if (arch) focus(state,bottom) else headline(state,bottom)
            timetable(state.times, bottom+4, h-bottom-14)
        }
        list && (!arch || look.layout == TimetableLayout.List) -> paperList(state)
        else -> {
            val split = if(h>=248) h*.6f else h*.705f
            if (arch) focus(state,split) else headline(state,split)
            grid(state.times,split,h-split-5)
        }
    }
    return listOfNotNull(next.spoken,state.place.takeIf { look.place },state.date.lead.takeIf { look.date },
        if (schedule) state.times.joinToString { it.name + " " + it.clock } else null).joinToString(". ")
}

internal fun Page.remaining(next: WidgetNextPrayer, x: Float, y: Float, room: Float, centered: Boolean = false) {
    if (!look.countdown) return
    val size = min(15f, h*.256f)*min(scale,1.15f)
    if (live) {
        timer = Countdown(x,y,room,min(size, room / 7f),centered,quiet,next.utcSeconds)
    } else {
        val left = next.utcSeconds - System.currentTimeMillis()/1000
        if (left>0) word(TimeText.timeLeftText(left),x,y,size,room,quiet,type.sans,
            if (centered) Paint.Align.CENTER else Paint.Align.LEFT,grow=1f)
    }
}

internal fun Page.strip(next: WidgetNextPrayer) {
    // Give the full heading and a 12-hour clock separate lines on the smallest strips.
    if (w < 210f && (next.heading != next.name || next.clock.length > 5)) {
        center(next.heading,h*.29f,min(15f,h*.28f),w-26,gold,type.sans)
        center(next.clock,h*.69f,min(26f,h*.39f),w-26)
        return
    }
    val wide = w >= 274 && look.countdown
    val end = if (wide) w*.62f else w-14
    val name = end*.45f
    val clock = end-name-10
    word(next.heading,14f,h/2,min(h*.39f,22f),name-14,ink,voice)
    word(next.clock,end,h/2,min(h*.51f,30f),clock,ink,voice,Paint.Align.RIGHT)
    if (wide) remaining(next,end+10,h/2,w-end-19)
}

private fun Page.detailPaint() = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = type.sans
    textSize = 12f * min(scale, 1.15f)
}

// Only the place may be shortened. The spoken description always has the full name.
internal fun Page.placeLabel(place: String, room: Float): String =
    TextUtils.ellipsize(place, detailPaint(), room, TextUtils.TruncateAt.END).toString()

internal fun Page.details(state: PrayerWidgetState.Ready, room: Float = w): String {
    if (!look.place) return if (look.date) state.date.lead else ""
    if (!look.date) return placeLabel(state.place, room)
    val suffix = "  ·  " + state.date.lead
    val space = room - detailPaint().measureText(suffix)
    return if (space >= 44f) placeLabel(state.place, space) + suffix else state.date.lead
}

private fun Page.focus(state: PrayerWidgetState.Ready, height: Float = h) {
    val next = state.next
    val arch = look.treatment == Treatment.Arch
    val room = if (arch) w*.66f else w-28
    val compactScene = w < 246 && (look.treatment == Treatment.Picture || look.treatment == Treatment.Home)
    val start = if (arch) min(50f,min(h,w*.61f)*.24f) else 5f
    val showDetail = (look.place || look.date) && height-start>=136 && w>215
    val bottom = when { showDetail -> height-38; compactScene -> height*.77f; else -> height-9 }
    val band = bottom-start
    val y = start+band*(if (look.countdown) .18f else .255f)
    val showArabic = look.arabic && room > 195 && next.heading == next.name
    if (showArabic) {
        word(next.heading,w*.516f,y,26f,room*.48f,ink,voice,Paint.Align.RIGHT)
        word(next.arabic,w*.565f,y,23f,room*.34f,gold,Typeface.DEFAULT)
    } else center(next.heading,y,min(26f,band*.22f),room)
    center(next.clock,start+band*(if(look.countdown) .531f else .61f),min(75f,band*.48f),room)
    remaining(next,w/2,start+band*.86f,room,true)
    if (showDetail) {
        line(w*.31f,bottom,w*.69f,bottom,gold,alpha=130)
        center(details(state, room),bottom+16,13f,room,quiet,type.sans)
    }
}

internal fun Page.heading(next: WidgetNextPrayer,x: Float,y: Float,room: Float,size: Float) {
    val both = look.arabic && next.heading==next.name
    val used = word(next.heading,x,y,size,if (both) room*.62f else room,ink,voice)
    if (both) word(next.arabic,x+used+11,y,size*.8f,room-used-12,gold,Typeface.DEFAULT)
}

internal fun Page.meta(state: PrayerWidgetState.Ready, y: Float) {
    if (look.place) {
        val room = if (look.date) w*.43f else w-42
        word(placeLabel(state.place, room),20f,y,13.4f,room,quiet)
    }
    if (look.date) word(state.date.lead,w-20,y,13.4f,if (look.place) w*.42f else w-42,quiet,align=Paint.Align.RIGHT)
}

private fun Page.headline(state: PrayerWidgetState.Ready, height: Float) {
    val next = state.next
    val header = (look.place || look.date) && height>=119
    if (header) meta(state,height*.145f)
    val top = if (header) height*.24f else 0f
    val band = height-top
    heading(next,20f,top+band*.16f,w*.61f,min(31f,band*.226f))
    word(next.clock,17f,top+band*(if (look.countdown) .52f else .60f),min(72f,band*.488f),w*.65f,ink,voice)
    remaining(next,21f,top+band*.865f,w*.66f)
}

private fun Page.paperList(state: PrayerWidgetState.Ready) {
    val arch = look.treatment == Treatment.Arch
    // A bright skyline behind the right column washes out the active time. Keep the centre of the scene visible.
    if (look.treatment == Treatment.Home || look.treatment == Treatment.Picture) {
        val shade = inks.ground
        val veil = Paint().apply {
            shader = LinearGradient(w*.36f,0f,w*.62f,0f,shade and 0xffffff,
                (shade and 0xffffff) or (181 shl 24),Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f,0f,w,h,veil)
    }
    val details = details(state, if (arch) w*.46f else w)
    val top = when {
        arch -> if (details.isBlank()) h*.25f else h*.33f
        details.isNotBlank() -> 43f
        else -> 7f
    }
    if (arch) {
        if (details.isNotBlank()) center(details,top-5,12f,w*.46f,gold,type.sans)
    } else if (top>10) {
        meta(state,top*.53f)
        line(19f,top,w-19,top,gold,alpha=84)
    }
    val split = w * if (arch) .51f else .567f
    val band = h-top-8
    val inset = if (arch) archInset+15f else 18f
    val room = split-inset-13f
    heading(state.next,inset,top+band*(if (look.countdown) .17f else .26f),room,min(27f,band*.2f))
    word(state.next.clock,inset-3,top+band*(if (look.countdown) .51f else .64f),min(70f,band*.44f),room,ink,voice)
    remaining(state.next,inset,top+band*.835f,room)
    line(split,top+15,split,h-20,gold,alpha=104)
    timetable(state.times,top+5,band-6,split)
}
