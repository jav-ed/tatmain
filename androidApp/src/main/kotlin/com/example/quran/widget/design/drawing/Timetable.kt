package com.example.quran.widget.design.drawing

import android.graphics.Paint
import android.graphics.Typeface
import com.example.quran.feature.prayer.widget.WidgetTime
import com.example.quran.widget.appearance.Treatment
import com.example.quran.widget.appearance.PaperStyle
import kotlin.math.min

internal fun Page.timetable(times: List<WidgetTime>, top: Float, height: Float, split: Float = 0f) {
    val full = split == 0f
    val bound = look.printedPaper && look.paper == PaperStyle.Bookplate
    val step = height/6
    val arabic = full && look.arabic && scale<1.5f
    val inset = if (full) 34f else split+11
    val end = w - when {
        full -> 34f
        bound -> 23f
        look.treatment == Treatment.Arch -> archInset+14f
        else -> 14f
    }
    val clockWidth = (end-inset)*(if(arabic) .32f else .48f)
    times.forEachIndexed { index, item ->
        val y = top + step*(index+.5f)
        val c = when { item.next -> gold; item.passed -> quiet; else -> ink }
        if (item.next) {
            if (full) {
                val wash = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; alpha = 32 }
                canvas.drawRoundRect(25f,y-step*.47f,w-25,y+step*.47f,9f,9f,wash)
            } else {
                val wash = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; alpha = 24 }
                canvas.drawRoundRect(split+4,y-step*.47f,end+6,y+step*.47f,6f,6f,wash)
                dot(split,y,3.3f,gold)
            }
        }
        val size = min(if(full) 16.5f else 13.4f,step*.68f)
        word(item.name,inset,y,size,if(arabic) clockWidth else end-inset-clockWidth-4,c,bold=item.next)
        word(item.clock,if(arabic) w/2 else end,y,size*1.17f,clockWidth,c,voice,
            if(arabic) Paint.Align.CENTER else Paint.Align.RIGHT,item.next)
        if (arabic) word(item.arabic,end,y,size*1.13f,clockWidth,c,Typeface.DEFAULT,Paint.Align.RIGHT,item.next)
    }
}

internal fun Page.grid(times: List<WidgetTime>, top: Float, height: Float) {
    val rows = if (height>=87) 2 else 1
    val columns = 6 / rows
    val margin = when {
        look.treatment == Treatment.Arch -> archInset+10f
        look.printedPaper && look.paper == PaperStyle.Bookplate -> 20f
        else -> 10f
    }
    val band = height/rows
    val width = (w-2*margin)/columns
    line(margin,top,w-margin,top,gold,alpha=115)
    times.forEachIndexed { index,item ->
        val x = margin+width*(index%columns+.5f)
        val y = top+band*(index/columns)
        val c = when { item.next -> gold; item.passed -> quiet; else -> ink }
        if (item.next) {
            line(x-18,y,x+18,y,gold,1.5f)
            dot(x,y,4.7f,inks.ground)
            dot(x,y,2.7f,gold)
        }
        val name = min(if(rows==2) 14.8f else 12.5f,band*.295f)
        word(item.name,x,y+band*.34f,name,width-3,c,type.sans,Paint.Align.CENTER,item.next)
        word(item.clock,x,y+band*.716f,min(if(rows==2) 22f else 16.4f,band*.378f),width-4,c,voice,Paint.Align.CENTER,item.next)
    }
}
