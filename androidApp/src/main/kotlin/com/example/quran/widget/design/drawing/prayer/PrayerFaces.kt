package com.example.quran.widget.design.drawing.prayer

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import com.example.quran.feature.prayer.widget.PrayerWidgetState
import com.example.quran.feature.prayer.widget.PrayerWidgetState.Ready
import com.example.quran.feature.prayer.widget.WidgetNextPrayer
import com.example.quran.widget.appearance.PaperStyle
import com.example.quran.widget.appearance.Treatment
import com.example.quran.widget.design.drawing.CAPITAL
import com.example.quran.widget.design.drawing.FIGURE
import com.example.quran.widget.design.drawing.Page
import com.example.quran.widget.design.drawing.archInset
import com.example.quran.widget.design.drawing.paper.paperAccent
import com.example.quran.widget.design.drawing.paper.paperFrame
import kotlin.math.min

/** Draws the prayer widget and returns what a screen reader says. [layout] is null while there are no times to lay out. */
internal fun Page.prayer(state: PrayerWidgetState, layout: PrayerLayout?): String {
    val (title, message) = when (state) {
        is PrayerWidgetState.Ask -> state.title to state.words
        is PrayerWidgetState.Quiet -> state.title to state.words
        is Ready -> {
            times(state, checkNotNull(layout) { "Prayer times need a layout" })
            return spoken(state, layout)
        }
    }
    if (look.printedPaper) paperAccent()
    val room = if (look.treatment == Treatment.Arch) w*.66f else w-28
    if (h>84) center(placeLabel(title, room),h*.42f,14f,room,gold,type.sans)
    center(message,if(h>84) h*.64f else h/2,min(26f,h*.31f),room)
    return "$title. $message"
}

private fun Page.spoken(state: Ready, layout: PrayerLayout): String {
    val dated = look.date && !layout.onlyTimes
    val times = if (layout == PrayerLayout.Line || layout == PrayerLayout.Focus) null else state.comingTimes.joinToString { it.name + " " + it.clock }
    return listOfNotNull(state.next.spoken, placeOf(state).takeIf { !layout.onlyTimes }, state.date.lead.takeIf { dated }, times).joinToString(". ")
}

private fun Page.times(state: Ready, layout: PrayerLayout) {
    if (layout.onlyTimes) {
        if (look.printedPaper) paperFrame()
        when (layout) {
            PrayerLayout.Row -> timesRow(state)
            PrayerLayout.Thread -> timesOnThread(state)
            else -> {
                val edge = if (look.printedPaper && look.paper == PaperStyle.Bookplate) 16f else 9f
                timetable(state, edge, h-2*edge)
            }
        }
        return
    }
    if (look.printedPaper) return printedPrayer(state, layout)
    val arch = look.treatment == Treatment.Arch
    fun heading(height: Float) = if (arch) focus(state,height) else headline(state,height)
    when (layout) {
        PrayerLayout.Line -> strip(state)
        PrayerLayout.Focus -> focus(state,h)
        PrayerLayout.Beside -> beside(state)
        PrayerLayout.Below -> {
            val bottom = h*.465f
            heading(bottom)
            timetable(state, bottom+4, h-bottom-14)
        }
        else -> {
            val split = if(h>=248) h*.6f else h*.705f
            heading(split)
            grid(state,split,h-split-5)
        }
    }
}

/** The next prayer in one line: its name with the time left under it, and the clock large at the other end. */
internal fun Page.strip(state: Ready) {
    val next = state.next
    // Give the full heading and a 12-hour clock separate lines on the smallest strips.
    if (w < 210f && (next.heading != next.name || next.clock.length > 5)) {
        center(next.heading,h*.29f,min(15f,h*.28f),w-26,coming,type.sans)
        center(next.clock,h*.69f,min(26f,h*.39f),w-26)
        return
    }
    val edge = if (w < 210f) 18f else 25f
    val clock = word(next.clock,w-edge,h/2,min(h*.56f,48f),w*.42f,ink,voice,Paint.Align.RIGHT,like = FIGURE)
    val right = w-edge-clock-14
    val under = (look.countdown || look.date) && right-edge >= 78f
    heading(next,edge,h*(if (under) .34f else .5f),right-edge,min(h*.33f,25f))
    if (under) foot(state,edge,h*.705f,right,stacked = false)
}

private fun Page.focus(state: Ready, height: Float) {
    val next = state.next
    val arch = look.treatment == Treatment.Arch
    val room = if (arch) w*.66f else w-28
    val compactScene = w < 246 && (look.treatment == Treatment.Picture || look.treatment == Treatment.Home)
    val start = if (arch) min(50f,min(h,w*.61f)*.24f) else 5f
    val details = details(state, room)
    val showDetail = details.isNotBlank() && height-start>=136 && w>215
    val bottom = when { showDetail -> height-38; compactScene -> height*.77f; else -> height-9 }
    val band = bottom-start
    val y = start+band*(if (look.countdown) .18f else .255f)
    val showArabic = look.arabic && room > 195 && next.heading == next.name
    if (showArabic) {
        val size = min(26f,band*.24f)
        word(next.heading,w*.516f,y,size,room*.48f,ink,voice,Paint.Align.RIGHT)
        word(next.arabic,w*.565f,y,size*.88f,room*.34f,coming,Typeface.DEFAULT)
    } else center(next.heading,y,min(26f,band*.22f),room)
    center(next.clock,start+band*(if(look.countdown) .531f else .61f),min(75f,band*.48f),room)
    if (showDetail || compactScene || h < 150f) remaining(next,w/2,start+band*.86f,room,true)
    else centredFoot(state,w/2,start+band*.86f,room)
    if (showDetail) {
        line(w*.31f,bottom,w*.69f,bottom,gold,alpha=130)
        center(details,bottom+16,13f,room,quiet,type.sans)
    }
}

internal fun Page.heading(next: WidgetNextPrayer,x: Float,y: Float,room: Float,size: Float) {
    // Beside a short room the Arabic name would shrink to a speck.
    val both = look.arabic && next.heading==next.name && room >= size*4.4f
    val used = word(next.heading,x,y,size,if (both) room*.62f else room,ink,voice,like = CAPITAL)
    if (both) word(next.arabic,x+used+11,y,size*.8f,room-used-12,coming,Typeface.DEFAULT)
}

private fun Page.headline(state: Ready, height: Float) {
    val next = state.next
    val place = placeOf(state).takeIf { height>=119 }
    if (place != null) meta(state,place,height*.145f)
    val top = if (place != null) height*.24f else 0f
    val band = height-top
    heading(next,20f,top+band*.18f,w*.61f,min(31f,band*.226f))
    word(next.clock,17f,top+band*(if (look.countdown || look.date) .52f else .60f),min(72f,band*.488f),w*.65f,ink,voice)
    foot(state,21f,top+band*.865f,w*.72f)
}

private fun Page.beside(state: Ready) {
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
    val place = placeOf(state)
    val details = if (arch) details(state,w*.46f) else ""
    val top = when {
        arch -> if (details.isBlank()) h*.25f else h*.33f
        place != null -> 43f
        else -> 6f
    }
    if (details.isNotBlank()) center(details,top-5,12f,w*.46f,gold,type.sans)
    if (place != null && !arch) {
        meta(state,place,top*.53f)
        line(19f,top,w-19,top,gold,alpha=84)
    }
    val split = w * if (arch) .51f else .567f
    val band = h-top-8
    val inset = if (arch) archInset+15f else 23f
    val room = split-inset-13f
    val counting = look.countdown || (look.date && !arch)
    heading(state.next,inset,top+band*(if (counting) .19f else .26f),room,min(27f,band*.2f))
    word(state.next.clock,inset-2,top+band*(if (counting) .505f else .64f),min(70f,band*.42f),room,ink,voice)
    val y = top+band*.825f
    if (arch) remaining(state.next,inset,y,room) else foot(state,inset,y,split-20,flush = true)
    timetable(state,top+5,band-6,split)
}
