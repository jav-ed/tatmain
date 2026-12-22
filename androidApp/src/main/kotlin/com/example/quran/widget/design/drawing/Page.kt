package com.example.quran.widget.design.drawing

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import com.example.quran.widget.appearance.Appearance
import kotlin.math.min

internal data class Inks(val text: Int, val quiet: Int, val gold: Int, val ground: Int) {
    /**
     * The next prayer (owner, 2026-12-22: two colours). Gold is what has come in, so a gold Fajr before its time read as if it were Fajr already. Green in every design,
     * light or deep by the ground it stands on.
     */
    val coming = if (Color.luminance(ground) < .4f) 0xff86e0c6.toInt() else 0xff0b7358.toInt()
}
internal data class Countdown(val x: Float, val y: Float, val width: Float, val size: Float, val center: Boolean, val color: Int, val target: Long)

internal class Page(val canvas: Canvas, val w: Float, val h: Float, val look: Appearance, val inks: Inks,
                    val type: Lettering, val scale: Float, val live: Boolean) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.FILTER_BITMAP_FLAG)
    val ink get() = inks.text
    val quiet get() = inks.quiet
    val gold get() = inks.gold
    val coming get() = inks.coming
    var timer: Countdown? = null

    /** The picture stays right until its next redraw, but something in it has moved on by this moment. */
    var stepAt: Long? = null
    val voice get() = if (look.serif) type.serif else type.sans

    // Centre by the actual glyphs. Newsreader numerals and Arabic marks have very different font metrics.
    // Words that stand in one row are centred by the same letter instead ([like]), so they share a baseline.
    fun word(value: String, x: Float, y: Float, size: Float, room: Float, color: Int = ink, face: Typeface = type.sans,
             align: Paint.Align = Paint.Align.LEFT, bold: Boolean = false, grow: Float = GROW, like: String = value): Float {
        require(room > 0) { "No room for widget text at $x, $y on $w × $h" }
        paint.apply {
            reset()
            isAntiAlias = true
            isSubpixelText = true
            this.color = color
            typeface = face
            textSize = size * min(scale, grow)
            type.cut(this, face, textSize, bold)
            textAlign = align
        }
        val measured = paint.measureText(value)
        if (measured > room) paint.textSize *= room / measured
        val bounds = Rect()
        paint.getTextBounds(like, 0, like.length, bounds)
        canvas.drawText(value, x, y - bounds.exactCenterY(), paint)
        return paint.measureText(value)
    }

    /** The largest size up to [size] at which each of [values] fits [room], so a row keeps one size instead of shrinking its longest word alone. */
    fun fitting(values: List<String>, size: Float, room: Float, face: Typeface): Float {
        val widest = values.maxOf { width(it, size, face) }
        return if (widest <= room) size else size * room / widest
    }

    /** The width [word] gives [value], in the bold of a marked word. */
    fun width(value: String, size: Float, face: Typeface = type.sans, grow: Float = GROW): Float {
        paint.apply { reset(); isAntiAlias = true; isSubpixelText = true; typeface = face; textSize = size * min(scale, grow); type.cut(this, face, textSize, strong = true) }
        return paint.measureText(value)
    }

    fun center(value: String, y: Float, size: Float, room: Float = w - 34, color: Int = ink, face: Typeface = voice) =
        word(value, w / 2, y, size, room, color, face, Paint.Align.CENTER)

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Int, width: Float = .75f, alpha: Int = 255) {
        paint.apply { reset(); isAntiAlias = true; this.color = color; this.alpha = alpha; strokeWidth = width }
        canvas.drawLine(x1, y1, x2, y2, paint)
    }

    fun dot(x: Float, y: Float, radius: Float, color: Int) {
        paint.apply { reset(); isAntiAlias = true; this.color = color }
        canvas.drawCircle(x,y,radius,paint)
    }
}

/** What the letters of a row are levelled by: words centred on their own shapes would dance, "Fajr" higher than "Asr". */
internal const val CAPITAL = "H"
internal const val FIGURE = "0"

// Widgets hold little text, so the reader's text size is followed only this far.
private const val GROW = 1.18f
