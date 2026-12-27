package com.example.quran.call.timetable

import android.content.Context
import android.os.Build
import android.graphics.*
import com.example.quran.core.language.words.PrayerCallTimetableText
import com.example.quran.core.scene.ScenePicture
import com.example.quran.widget.appearance.Appearance
import com.example.quran.widget.design.drawing.Inks
import com.example.quran.widget.design.drawing.Lettering
import com.example.quran.widget.design.drawing.Page
import com.example.quran.widget.design.drawing.widgetPreview
import kotlin.math.min
import kotlin.math.roundToInt

internal class TimetableDrawing(context: Context) {
    private val type by lazy { Lettering(context.assets) }
    private val dusk by lazy { context.widgetPreview(ScenePicture.Dusk) }

    /** Modern shades use shared memory. Keep the two legacy bitmaps together below 600 KiB. */
    fun draw(plan: TimetablePlan, expanded: Boolean, dark: Boolean, widthDp: Int, fontScale: Float, panorama: Bitmap? = null): Bitmap {
        val wideClock = plan.times.any { it.clock.length > 5 }
        val roomy = wideClock || fontScale > 1.08f || widthDp < 375
        val horizon = plan.choices.design == TimetableDesign.Horizon
        val w = if (expanded) 260f else 252f
        val h = when {
            !expanded -> 46f
            horizon && !roomy -> 184f
            else -> 202f
        }
        val ink = if (dark) Color.WHITE else 0xff142727.toInt()
        val quiet = if (dark) 0xffd0dbd9.toInt() else 0xff374c48.toInt()
        val accent = if (plan.choices.design == TimetableDesign.AllSix) {
            if (dark) MINT else TEAL
        } else if (dark) GOLD else 0xff804f09.toInt()
        val ratio = if (Build.VERSION.SDK_INT >= 31) 3f else if (expanded) 1.4f else 2f
        val bitmap = Bitmap.createBitmap((w*ratio).roundToInt(), (h*ratio).roundToInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap).apply { scale(ratio, ratio) }
        val page = Page(canvas, w, h, Appearance(), Inks(ink, quiet, accent, Color.TRANSPARENT), type,
            if (roomy) fontScale.coerceIn(1f, 1.28f) else 1f, false)
        with(page) {
            when {
                expanded && (!horizon || roomy) -> list(plan)
                horizon -> horizon(plan, if (expanded) 118f else h, panorama ?: dusk, roomy)
                !roomy && !plan.showTomorrow && plan.choices.design == TimetableDesign.AllSix -> strip(plan, dark, 0f)
                else -> pair(plan, roomy)
            }
            if (expanded && horizon && !roomy) strip(plan, dark, h-46f)
        }
        return bitmap
    }
}

private const val MINT = 0xff9ae3cc.toInt()
private const val TEAL = 0xff0c6151.toInt()
private const val GOLD = 0xffffda8f.toInt()

private fun Page.strip(plan: TimetablePlan, dark: Boolean, top: Float) {
    val widths = floatArrayOf(38f, 44f, 41f, 40f, 49f, 40f)
    var left = 0f
    plan.times.forEachIndexed { index, time ->
        val width = widths[index]*w/252f
        val x = left + width/2
        val lit = plan.selected?.index == index
        val filled = lit && plan.choices.design == TimetableDesign.AllSix
        if (filled) {
            paint.apply { reset(); isAntiAlias = true; color = gold }
            canvas.drawRoundRect(left,top+1,left+width,top+45,10f,10f,paint)
        } else if (lit) line(x-11,top,x+11,top,gold,2f)
        val color = when {
            filled -> if (dark) 0xff07352c.toInt() else Color.WHITE
            lit -> gold
            else -> ink
        }
        word(time.name, x, top+14, 11.6f, width-3, if (lit) color else quiet, type.sans, Paint.Align.CENTER, lit)
        word(time.clock, x, top+31, 13.2f, width-4, color, type.sans, Paint.Align.CENTER, true)
        left += width
    }
}

private fun Page.list(plan: TimetablePlan) {
    val extra = plan.next.index == null
    val band = h / if (extra) 7 else 6
    fun entry(i: Int, name: String, clock: String, label: String?) {
        val y = (i+.5f)*band
        if (label != null) {
            paint.apply { reset(); isAntiAlias = true; color = gold; alpha = 34 }
            canvas.drawRoundRect(0f,y-band*.47f,w,y+band*.47f,9f,9f,paint)
        }
        val c = if (label == null) quiet else gold
        val t = if (label == null) ink else gold
        prayerSymbol(if (i == 6) 0 else i, 15f, y, c)
        val right = word(clock,w-8,y,16.3f,86f,t,type.sans,Paint.Align.RIGHT,label != null)
        val nameWidth = word(name,31f,y,15f,w-right-(if (label == null) 58 else 91),c,type.sans, bold = label != null)
        val end = w-18-right
        if (label != null) word(label,end,y,11.8f,end-nameWidth-40,gold,type.sans,Paint.Align.RIGHT,true)
        else if (end > nameWidth+50) line(nameWidth+42,y,end,y,quiet,.7f,53)
    }
    plan.times.forEachIndexed { i, time -> entry(i,time.name,time.clock,plan.selected?.takeIf { it.index == i }?.label) }
    if (extra) entry(6, PrayerCallTimetableText.tomorrowName(plan.next.name),plan.next.clock, if (plan.selected == plan.next) PrayerCallTimetableText.next else null)
}

private fun Page.pair(plan: TimetablePlan, roomy: Boolean) {
    listOf(plan.first, plan.second).forEachIndexed { i, m ->
        val lit = m == plan.selected
        val title = listOf(m.name, m.label).filter(String::isNotEmpty).joinToString(" · ")
        if (roomy) {
            val y = 12f + i*22f
            word(title,2f,y,15f,151f,if (lit) gold else quiet,type.sans,bold = lit)
            word(m.clock,w-2,y,16f,92f,if (lit) gold else ink,type.sans,Paint.Align.RIGHT,true)
        } else {
            val x = if (i == 0) 6f else w/2+14
            val c = if (lit) gold else quiet
            prayerSymbol(m.index ?: 0,x+7,11f,c)
            word(title,x+19,11f,12.7f,w/2-34,c,type.sans,bold = lit)
            word(m.clock,x,33f,22f,w/2-20,if (lit) gold else ink,type.serif)
        }
    }
    if (!roomy) line(w/2,4f,w/2,h-4,quiet,.8f,75)
}

private fun Page.horizon(plan: TimetablePlan, height: Float, art: Bitmap, roomy: Boolean) {
    val box = RectF(0f,0f,w,height)
    val hero = height > 60
    val focus = plan.selected ?: plan.first
    val other = if (focus == plan.first) plan.second else plan.first
    val text = listOf(other.label, "${other.name} ${other.clock}").filter(String::isNotEmpty).joinToString(" · ")
    canvas.save()
    canvas.clipPath(Path().apply { addRoundRect(box, 12f,12f,Path.Direction.CW) })
    paint.apply { reset(); isAntiAlias = true; isFilterBitmap = true }
    val frame = art.height * (w/art.width)
    val y = if (art.width > art.height) (height - frame) * (if (hero) .74f else .81f) else height*.77f-frame*.60f
    canvas.drawBitmap(art,null,RectF(0f,y,w,y+frame),paint)
    paint.shader = LinearGradient(0f,0f,w,0f, intArrayOf(0xff001c23.toInt(),0xee001c23.toInt(),0x00001c23),
        floatArrayOf(0f,.37f,.87f),Shader.TileMode.CLAMP)
    canvas.drawRect(box,paint)
    canvas.restore()
    val heading = if (focus == plan.next) "${focus.label} · ${focus.name}" else focus.name
    val title = word(heading,12f,if (hero) 30f else 13f,if (hero) 27f else 18f,if (hero) 168f else 111f,Color.WHITE,type.serif)
    word(focus.clock,if (hero) 12f else title+21,if (hero) 61f else 13f,if (hero) 30f else 15f,
        if (hero) 154f else 87f, if (hero) Color.WHITE else GOLD,if (hero) type.serif else type.sans,bold = !hero)
    word(text,12f,if (hero) 93f else 34f,if (hero || roomy) 14f else 13f,175f,if (hero) GOLD else Color.WHITE,type.sans)
}
