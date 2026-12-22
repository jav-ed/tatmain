package com.example.quran.widget.design.drawing.prayer

import android.graphics.Paint
import android.graphics.Typeface
import com.example.quran.feature.prayer.widget.PrayerWidgetState.Ready
import com.example.quran.widget.appearance.PaperStyle
import com.example.quran.widget.appearance.Treatment
import com.example.quran.widget.design.drawing.CAPITAL
import com.example.quran.widget.design.drawing.FIGURE
import com.example.quran.widget.design.drawing.Page
import com.example.quran.widget.design.drawing.archInset
import kotlin.math.min

/** The six times as a list: over the whole card, or right of the thread at [split]. */
internal fun Page.timetable(state: Ready, top: Float, height: Float, split: Float = 0f) {
    val times = state.comingTimes
    val full = split == 0f
    val narrow = w < WIDE
    val bound = look.printedPaper && look.paper == PaperStyle.Bookplate
    val step = height/6
    val arabic = full && !narrow && look.arabic && scale<1.5f
    // A card of three columns gives its margins to the words.
    val tight = w < 330f
    val inset = when { !full -> split + if (tight) 14f else 17f; narrow && bound -> 27f; narrow -> 21f; else -> 34f }
    val end = w - when {
        full -> inset
        bound -> 24f
        look.treatment == Treatment.Arch -> archInset+14f
        else -> if (tight) 18f else 23f
    }
    // One size for all rows, so that the longest name and the longest clock fit side by side. The clocks are drawn a little larger than the names.
    val wanted = min(when { !full -> 15f; scale > 1.65f -> 20f; else -> 16.5f },step*.62f)
    val names = times.maxOf { width(it.name,wanted) }
    val clocks = times.maxOf { width(it.clock,wanted*CLOCK,voice) }
    val room = if (arabic) (end-inset)*.64f else end-inset-10f
    val share = min(1f,room/(names+clocks))
    val size = wanted*share
    val nameWidth = names*share+1f
    val clockWidth = if (arabic) (end-inset)*.32f else clocks*share+1f
    fun row(index: Int) = top + step*(index+.5f)
    if (!full) dayThread(state, top, top+height, split, .85f, upright = true, stop = ::row)
    times.forEachIndexed { index, item ->
        val y = row(index)
        val c = tone(item)
        if (item.next) {
            val wash = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = coming; alpha = 32 }
            val pad = if (tight && !full) 7f else 9f
            canvas.drawRoundRect(inset-pad,y-step*.47f,end+pad,y+step*.47f,8f,8f,wash)
        }
        word(item.name,inset,y,size,nameWidth,c,bold=item.next,like=CAPITAL)
        word(item.clock,if(arabic) w/2 else end,y,size*CLOCK,clockWidth,c,voice,
            if(arabic) Paint.Align.CENTER else Paint.Align.RIGHT,item.next,like=FIGURE)
        if (arabic) word(item.arabic,end,y,size*1.13f,clockWidth,c,Typeface.DEFAULT,Paint.Align.RIGHT,item.next)
    }
}

/** The six times side by side under the thread, or in two rows under a plain line: a day that breaks in the middle is no thread. */
internal fun Page.grid(state: Ready, top: Float, height: Float) {
    val times = state.comingTimes
    val rows = if (height>=87) 2 else 1
    val columns = 6 / rows
    val margin = when {
        look.treatment == Treatment.Arch -> archInset+10f
        look.printedPaper && look.paper == PaperStyle.Bookplate -> 20f
        else -> 10f
    }
    val band = height/rows
    val width = (w-2*margin)/columns
    fun column(index: Int) = margin+width*(index%columns+.5f)
    if (rows==1) dayThread(state, margin, w-margin, top, .9f, stop = ::column) else line(margin,top,w-margin,top,gold,alpha=115)
    val name = fitting(times.map { it.name },min(if(rows==2) 14.8f else 12.5f,band*.295f),width-3,type.sans)
    val clock = fitting(times.map { it.clock },min(if(rows==2) 22f else 16.4f,band*.378f),width-4,voice)
    times.forEachIndexed { index,item ->
        val x = column(index)
        val y = top+band*(index/columns)
        val c = tone(item)
        word(item.name,x,y+band*.34f,name,width,c,type.sans,Paint.Align.CENTER,item.next,like=CAPITAL)
        word(item.clock,x,y+band*.716f,clock,width,c,voice,Paint.Align.CENTER,item.next,like=FIGURE)
    }
}

private const val CLOCK = 1.17f
