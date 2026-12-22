package com.example.quran.widget.design.drawing.personal

import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import com.example.quran.feature.calendar.widget.DateWidgetState
import com.example.quran.feature.reader.widget.ReadingWidgetState
import com.example.quran.widget.appearance.Treatment
import com.example.quran.widget.design.drawing.CAPITAL
import com.example.quran.widget.design.drawing.Page
import com.example.quran.widget.design.drawing.arch
import com.example.quran.widget.design.drawing.paper.paperAccent
import kotlin.math.min

internal fun Page.day(state: DateWidgetState): String {
    if (look.printedPaper) {
        if (h >= 100f) {
            printedDate(state)
            return state.spoken
        }
        paperAccent()
    }
    val d = state.date
    val arch = look.treatment == Treatment.Arch
    if (h < 100 && w < 205f) {
        val twoLines = h >= 50f
        center(d.lead, if (twoLines) h*.36f else h/2, 19f, w-30)
        if (twoLines) center(d.other ?: d.weekday, h*.71f, 13f, w-28, quiet, type.sans)
    } else if (h < 100) {
        // The day of today at one end, what comes next at the other.
        val edge = 25f
        val low = h < 47f
        val coming = state.coming?.takeIf { w >= 300f && !low && look.date }
        val end = if (coming != null || low) w*.6f else w-edge
        val size = min(h*.58f, 48f)
        val x = edge + word(d.leadDay,edge,h/2,size,w*.2f,ink,voice) + 13
        word(d.leadRest,x,if (low) h/2 else h*.35f,min(19f, h*.27f),end-x,ink,voice,like = CAPITAL)
        if (!low) word(d.other ?: d.weekday,x,h*.69f,13f,end-x,quiet,like = CAPITAL)
        val right = w-edge
        if (coming != null) {
            // The short name fits a strip. The spoken text has the whole one.
            word(coming.name.substringBefore(" ("),right,h*.35f,13.5f,right-w*.6f-8,gold,align = Paint.Align.RIGHT,like = CAPITAL)
            word(coming.timing,right,h*.69f,13f,right-w*.6f-8,quiet,align = Paint.Align.RIGHT,like = CAPITAL)
        } else if (low) word(d.weekday,right,h/2,13f,right-w*.6f-8,quiet,align = Paint.Align.RIGHT,like = CAPITAL)
    } else {
        val next = state.coming?.takeIf { w >= 250 && h >= 163 && look.date }
        val bottom = if (next != null) h-54 else h
        val top = if (arch) min(51f,h*.24f) else 7f
        val room = bottom-top
        val band = if (arch) w*.69f else w-28
        center(d.weekday,top+room*.1f,min(14f,room*.128f),band,gold,type.sans)
        // Large enough at every text size. Growing, it would touch the month.
        word(d.leadDay,w/2,top+room*.39f,min(79f,room*.418f),band,ink,voice,Paint.Align.CENTER,grow = 1f)
        center(d.leadRest,top+room*.697f,min(23f,room*.144f),band)
        d.other?.let { center(it,top+room*.863f,min(14f,room*.123f),band,quiet,type.sans) }
        if (next!=null) {
            line(w*.16f,bottom,w*.84f,bottom,gold,alpha=112)
            center(next.name,bottom+15,14f,band,gold,type.sans)
            center(next.timing,bottom+35,13f,band,quiet,type.sans)
        }
    }
    return state.spoken
}

internal fun Page.reading(state: ReadingWidgetState): String {
    if (look.printedPaper) {
        if (h >= 100f) {
            printedReading(state)
            return state.spoken
        }
        paperAccent()
    }
    val narrow = w<230
    val line = h<90
    val arabic = look.arabic && (!narrow || !line)
    val seam = state.ayah != null && look.progress && !line
    val arch = look.treatment == Treatment.Arch && !line
    val margin = if (arch) w*.155f else 17f
    val room = w-2*margin
    val detail = if (line || narrow) state.ayah ?: state.label else listOfNotNull(state.ayah,state.page).joinToString(" · ")
    if (!arch && !narrow) {
        paint.color = gold
        canvas.drawPath(Path().apply {
            moveTo(20f,0f); lineTo(31f,0f); lineTo(31f,33f); lineTo(25.5f,28f); lineTo(20f,33f); close()
        },paint)
    }
    if (narrow && !line || arch) {
        val top = if (arch) min(54f,h*.24f) else 6f
        val height = h-top-10
        if (arabic) center(state.arabicName,top+height*.26f,min(33f,height*.25f),room,ink,Typeface.DEFAULT)
        center(state.name,top+height*(if (arabic) .56f else .4f),min(27f,height*.2f),room)
        center(detail,top+height*.79f,13f,room,quiet,type.sans)
    } else {
        val left = if (narrow) margin else 43f
        val column = (if (arabic) w*.64f else w-margin)-left
        if (!line) word(state.label,left,h*.17f,14f,column,gold)
        word(state.name,left,h*(if(line) .33f else .47f),if (line) min(23f,h*.33f) else min(38f,h*.21f),column,ink,voice)
        word(detail,left,h*(if(line) .72f else .72f),if (line) 13f else 14.5f,w-left-margin-(if(line && arabic) w*.31f else 0f),quiet)
        if (arabic) word(state.arabicName,w-margin,h*.48f,if(line) min(30f,h*.42f) else min(46f,h*.25f),w*.29f,ink,Typeface.DEFAULT,Paint.Align.RIGHT)
    }
    if (seam) {
        line(margin,h-13,w-margin,h-13,ink,2f,42)
        line(margin,h-13,margin+room*state.progress,h-13,gold,2f)
    }
    return state.spoken
}
