package com.example.quran.widget.design.drawing.personal

import android.graphics.Paint
import android.graphics.Typeface
import com.example.quran.feature.calendar.widget.DateWidgetState
import com.example.quran.feature.reader.widget.ReadingWidgetState
import com.example.quran.widget.appearance.PaperStyle
import com.example.quran.widget.design.drawing.Page
import com.example.quran.widget.design.drawing.paper.binding
import com.example.quran.widget.design.drawing.paper.dial
import com.example.quran.widget.design.drawing.paper.olive
import com.example.quran.widget.design.drawing.paper.paperAccent
import kotlin.math.min

private val middle = Paint.Align.CENTER

private fun Page.progress(state: ReadingWidgetState, left: Float, y: Float, right: Float) {
    if (!look.progress || state.ayah == null) return
    val current = left+(right-left)*state.progress
    line(left, y, right, y, gold, 1.15f, 104)
    line(left, y, current, y, gold, 2.4f)
    dot(current, y, 3f, gold)
}

internal fun Page.printedReading(state: ReadingWidgetState) {
    val wide = w >= 250f && h >= 148f
    if (look.paper == PaperStyle.Meridian && wide) {
        meridianReading(state)
        return
    }
    val olive = look.paper == PaperStyle.Olive
    val bound = look.paper == PaperStyle.Bookplate
    val top = when {
        bound -> 12f
        olive && !wide -> h*.16f
        look.paper == PaperStyle.Meridian -> h*.17f
        else -> 5f
    }
    val foot = if (bound) 19f else 13f
    val area = h-top-foot
    when {
        bound -> binding(h*.45f, area, true)
        olive && wide -> olive(w*.425f, h*.78f)
        olive -> olive(w*.38f, top*1.1f, corner = true)
        else -> paperAccent()
    }
    val leading = olive && wide
    val x = if (leading) 21f else w/2
    val align = if (leading) Paint.Align.LEFT else middle
    val room = when { leading -> w*.54f-x; bound -> w*.68f; else -> w-28 }
    val words = if (wide && state.ayah != null) state.ayah + "  ·  " + state.page else state.ayah
    val nameY = if (look.arabic) .37f else .49f
    word(state.label, x, top+area*.12f, min(16f,area*.122f), room, quiet, type.sans, align)
    word(state.name, x, top+area*nameY, min(49f,area*.28f), room, ink, voice, align)
    if (words != null) {
        word(words, x, top+area*(if (look.arabic) .61f else .8f), min(15f,area*.112f), room, ink, type.sans, align)
    }
    if (look.arabic) {
        word(state.arabicName, x, top+area*(if (words == null) .72f else .833f),
            min(36f,area*.208f), room, gold, Typeface.DEFAULT, align)
    }
    progress(state, 23f, h-foot, w-23)
}

private fun Page.meridianReading(state: ReadingWidgetState) {
    val x = w*.28f
    val y = h*.705f
    val radius = min(w*.245f,h*.48f)
    val right = w*.775f
    word(state.label, x, h*.1f, 16f, w*.5f, ink, type.sans, middle)
    line(20f,h*.18f,w-20,h*.18f,gold,alpha=135)
    line(2*x,h*.25f,2*x,h*.91f,gold,alpha=135)
    dial(x, y, radius)
    if (look.arabic) word(state.arabicName,x,y-radius*.4f,radius*.34f,radius*1.12f,gold,Typeface.DEFAULT,middle)
    word(state.name,x,if (look.arabic) y+radius*.075f else y-radius*.14f,
        radius*.43f,radius*1.44f,ink,voice,middle)
    state.ayah?.let { word(it,right,h*.49f,20f,w*.37f,ink,voice,middle) }
    word(state.page,right,h*(if (state.ayah == null) .56f else .65f),16f,w*.37f,quiet,type.sans,middle)
    progress(state,w*.62f,h*.8f,w*.93f)
}

internal fun Page.printedDate(state: DateWidgetState) {
    val d = state.date
    val wide = w >= 250f && h >= 156f
    val event = state.coming?.takeIf { wide && look.date }
    val bound = look.paper == PaperStyle.Bookplate
    val olive = look.paper == PaperStyle.Olive
    if (look.paper == PaperStyle.Meridian && event == null) {
        val radius = min(w*.45f, h*.46f)
        val y = h*.595f
        dial(w/2, y, radius)
        center(d.weekday, y-radius*.456f, radius*.19f, radius*1.04f, quiet, type.sans)
        word(d.leadDay, w/2, y-radius*.055f, radius*.57f, radius*1.31f, ink, voice, middle, grow = 1f)
        center(d.leadRest, y+radius*.316f, radius*.214f, radius*1.30f)
        d.other?.let { center(it, h*.9f, min(16f, h*.108f), w-26f, gold, type.sans) }
        return
    }
    if (look.paper == PaperStyle.Meridian && event != null) {
        val x = w*.28f
        val radius = min(w*.245f,h*.48f)
        word(d.weekday,x,h*.1f,16f,w*.5f,ink,type.sans,middle)
        d.other?.let { word(it,w*.775f,h*.1f,15f,w*.38f,quiet,type.sans,middle) }
        line(20f,h*.18f,w-20,h*.18f,gold,alpha=135)
        line(2*x,h*.25f,2*x,h*.91f,gold,alpha=135)
        dial(x,h*.705f,radius)
        word(d.leadDay,x,h*.59f,radius*.73f,radius*1.26f,ink,voice,middle,grow = 1f)
        word(d.leadRest,x,h*.83f,radius*.24f,radius*1.38f,ink,voice,middle)
        eventTitle(event.name, w*.775f, w*.38f)
        word(event.timing,w*.775f,h*.70f,15f,w*.38f,gold,type.sans,middle)
        return
    }
    val top = if (bound) 13f else 5f
    val bottom = h-top-(if (event != null) 46f else 0f)
    val band = bottom-top
    val left = olive && w >= 250f
    val x = if (left) 21f else w/2
    val align = if (left) Paint.Align.LEFT else middle
    val room = when { left -> w*.52f-x; bound -> w*.68f; else -> w-25 }
    if (bound) binding(h*.43f, band, true)
    if (olive) olive(if (left) w*.475f else w*.31f, if (left) bottom else h*.21f, corner = !left)
    val weekdayRoom = if (olive && !left) w*.56f else room
    word(d.weekday,x,top+band*.105f,min(16f,band*.13f),weekdayRoom,quiet,type.sans,align)
    word(d.leadDay,x,top+band*.394f,min(79f,band*.41f),room,ink,voice,align,grow = 1f)
    word(d.leadRest,x,top+band*.676f,min(24f,band*.144f),room,ink,voice,align)
    d.other?.let { word(it,x,top+band*.88f,min(18f,band*.12f),room,gold,type.sans,align) }
    if (event != null) {
        line(22f,bottom+1,w-22,bottom+1,gold,alpha=126)
        // It stands where the date above it stands.
        val eventX = if (left) 22f else x
        word(event.name,eventX,bottom+15,14f,w-44,gold,type.sans,align)
        word(event.timing,eventX,bottom+33,13f,w-44,quiet,type.sans,align)
    }
}

// Keep the calendar's wording intact. Prefer a break before a parenthetical title.
private fun Page.eventTitle(name: String, x: Float, room: Float) {
    val measure = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = voice
        textSize = 20f * min(scale, 1.18f)
    }
    val space = name.indices.filter { name[it] == ' ' }
    if (measure.measureText(name) <= room || space.isEmpty()) {
        word(name, x, h*.50f, 20f, room, ink, voice, middle)
        return
    }
    val cut = name.indexOf(" (").takeIf { it > 0 } ?: space.minBy { index ->
        maxOf(measure.measureText(name, 0, index), measure.measureText(name, index+1, name.length))
    }
    word(name.substring(0, cut), x, h*.44f, 20f, room, ink, voice, middle)
    word(name.substring(cut+1), x, h*.57f, 16f, room, quiet, type.sans, middle)
}
