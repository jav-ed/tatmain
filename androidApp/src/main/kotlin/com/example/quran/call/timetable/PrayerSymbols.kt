package com.example.quran.call.timetable

import android.graphics.Paint
import androidx.core.graphics.PathParser
import com.example.quran.widget.design.drawing.Page

// Lucide strokes in the same 24-unit view box as the in-app icons.
private const val DAYBREAK = "M2 20h20M4 16h-2m20 0h-2M6.34 10.34l-1.4-1.4m12.72 1.4 1.4-1.4M8 16a4 4 0 1 1 8 0"
private const val MOON = "M20.985 12.486a9 9 0 1 1-9.473-9.471c.405-.022.617.461.405.803a6.5 6.5 0 0 0 8.265 8.265c.342-.212.825 0 .803.403"
private val symbols = listOf(
    "M3 19h18M6 22h12M7.5 15a7 7 0 0 1 5-12 5 5 0 0 0 6 7 7 7 0 0 1-2.5 5",
    DAYBREAK + "M12 9V2m-3 3 3-3 3 3",
    "M16 12a4 4 0 1 1-8 0a4 4 0 1 1 8 0M12 2v2m0 16v2M2 12h2m16 0h2M4.93 4.93l1.42 1.42m11.3 11.3 1.42 1.42M19 5l-1.4 1.4M6.4 17.6 5 19",
    "M13 9a4 4 0 1 1-8 0a4 4 0 1 1 8 0M9 1v1M1 9h1m14 0h1M3.3 3.3l.7.7m10 0 .7-.7M4 14l-.7.7M4 21h16M8 17h13",
    DAYBREAK + "M12 2v7m-3-3 3 3 3-3",
    MOON + "M17 2v6m-3-3h6",
).map { PathParser.createPathFromPathData(it) }

internal fun Page.prayerSymbol(index: Int, x: Float, y: Float, tint: Int) {
    canvas.save()
    canvas.translate(x - 8, y - 8)
    canvas.scale(16f / 24, 16f / 24)
    paint.apply {
        reset()
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeWidth = 1.8f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = tint
    }
    canvas.drawPath(symbols[index], paint)
    canvas.restore()
}
