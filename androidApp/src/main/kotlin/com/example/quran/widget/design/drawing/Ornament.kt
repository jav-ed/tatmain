package com.example.quran.widget.design.drawing

import android.graphics.*
import kotlin.math.*

// Both the border and the timetable measure from the same inner edge.
internal val Page.archInset get() = if (w >= 248) w*.048f else w*.134f

/** [flat] leaves the arch out where six times need the full width: the rosettes stay, dimmed. */
internal fun Page.arch(flat: Boolean = false) {
    val top = min(h, w * .61f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; alpha = 88; style = Paint.Style.STROKE; strokeWidth = .55f }
    // A repeating twelve-petal rosette, mirrored about the centre seam.
    val r = min(23f, w * .088f)
    val petal = Path().apply {
        moveTo(0f,0f)
        lineTo(.29f*r,-.079f*r); lineTo(.58f*r,0f); lineTo(.29f*r,.079f*r); close()
        moveTo(.58f*r,0f); lineTo(.73f*r,-.195f*r); lineTo(.865f*r,-.23f*r); lineTo(r,0f)
        lineTo(.865f*r,.23f*r); lineTo(.73f*r,.195f*r); close()
    }
    for (row in 0..ceil(h / (r * 1.732)).toInt()) {
        val n = ceil(w/(4*r)).toInt()
        for (col in -n..n) {
            canvas.save()
            canvas.translate(w/2 + r*(2*col + row%2), row*1.73205f*r)
            repeat(12) { canvas.drawPath(petal, paint); canvas.rotate(30f) }
            canvas.restore()
        }
    }
    if (flat || h < 98) {
        paint.apply { style = Paint.Style.FILL; color = inks.ground; alpha = 209 }
        canvas.drawPaint(paint)
        return
    }
    val l = archInset
    val border = Path().apply {
        moveTo(l,h+3)
        lineTo(l,top*.53f)
        cubicTo(l-w*.06f,top*.42f,l-w*.025f,top*.27f,l+w*.11f,top*.265f)
        cubicTo(w*.29f,top*.14f,w*.33f,top*.16f,w*.395f,top*.15f)
        cubicTo(w*.44f,top*.088f,w*.478f,top*.115f,w*.5f,top*.046f)
        cubicTo(w*.522f,top*.115f,w*.56f,top*.088f,w*.605f,top*.15f)
        cubicTo(w*.67f,top*.16f,w*.71f,top*.14f,w-l-w*.11f,top*.265f)
        cubicTo(w-l+w*.025f,top*.27f,w-l+w*.06f,top*.42f,w-l,top*.53f)
        lineTo(w-l,h+3); close()
    }
    paint.apply {
        style = Paint.Style.FILL; alpha = 255
        shader = RadialGradient(w/2,h*.45f,max(w,h)*.61f,0xff174945.toInt(),0xff092927.toInt(),Shader.TileMode.CLAMP)
    }
    canvas.drawPath(border,paint)
    paint.apply {
        style = Paint.Style.STROKE; strokeWidth = 1.2f
        shader = LinearGradient(0f,0f,w,h,intArrayOf(0xff9b7034.toInt(),gold,0xffc28f46.toInt(),gold),null,Shader.TileMode.CLAMP)
    }
    canvas.drawPath(border,paint)
    paint.strokeWidth = .55f
    canvas.save()
    canvas.scale(1-9/w,1-4/top,w/2,top)
    canvas.drawPath(border,paint)
    canvas.restore()
    if (top >= 92) {
        val x = w/2
        canvas.save()
        if (w<220) canvas.scale(.65f,.65f,x,top*.2f)
        val y = top*.18f
        paint.shader = null; paint.style = Paint.Style.FILL; paint.color = gold
        canvas.drawPath(Path().apply {
            moveTo(x,y-8); cubicTo(x,y-4,x-4,y,x-4,y+2)
            cubicTo(x-4,y+7,x+4,y+7,x+4,y+2); cubicTo(x+4,y,x,y-4,x,y-8)
        },paint)
        canvas.restore()
    }
}
