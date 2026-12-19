package com.example.quran.widget.design.drawing

import android.content.res.AssetManager
import android.graphics.*
import com.example.quran.widget.appearance.Appearance
import kotlin.math.min

internal class Lettering(assets: AssetManager) {
    private val root = "composeResources/com.example.quran.resources/font/"
    val serif = Typeface.createFromAsset(assets, root + "newsreader.ttf")
    val sans = Typeface.createFromAsset(assets, root + "figtree.ttf")
}

internal data class Inks(val text: Int, val quiet: Int, val gold: Int, val ground: Int)
internal data class Countdown(val x: Float, val y: Float, val width: Float, val size: Float, val center: Boolean, val color: Int, val target: Long)

internal class Page(val canvas: Canvas, val w: Float, val h: Float, val look: Appearance, val inks: Inks,
                    val type: Lettering, val scale: Float, val live: Boolean) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.FILTER_BITMAP_FLAG)
    val ink get() = inks.text
    val quiet get() = inks.quiet
    val gold get() = inks.gold
    var timer: Countdown? = null
    val voice get() = if (look.serif) type.serif else type.sans

    // Centre by the actual glyphs. Newsreader numerals and Arabic marks have very different font metrics.
    fun word(value: String, x: Float, y: Float, size: Float, room: Float, color: Int = ink, face: Typeface = type.sans,
             align: Paint.Align = Paint.Align.LEFT, bold: Boolean = false, grow: Float = 1.18f): Float {
        require(room > 0) { "No room for widget text at $x, $y on $w × $h" }
        paint.apply {
            reset()
            isAntiAlias = true
            isSubpixelText = true
            this.color = color
            typeface = face
            isFakeBoldText = bold
            textSize = size * min(scale, grow)
            textAlign = align
        }
        val measured = paint.measureText(value)
        if (measured > room) paint.textSize *= room / measured
        val bounds = Rect()
        paint.getTextBounds(value, 0, value.length, bounds)
        canvas.drawText(value, x, y - bounds.exactCenterY(), paint)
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
