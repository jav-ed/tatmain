package com.example.quran.feature.settings.reading.controls.theme

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.ThemePalette

// Bars stand for the words: a picture of a page never holds a made-up text. The Arabic is set from the right and the translation from the left, as the reader sets them.

/** A paper as a page no larger than a fingertip: Arabic in its ink, a line of translation, and its accent. */
internal fun DrawScope.drawSmallPage(palette: ThemePalette) {
    val pad = 7.dp.toPx()
    val width = size.width - pad * 2
    bar(palette.ink, size.width - pad - width, pad + 1.dp.toPx(), width, 4.dp.toPx())
    bar(palette.ink, size.width - pad - width * .7f, pad + 10.dp.toPx(), width * .7f, 4.dp.toPx())
    bar(palette.ink.copy(alpha = TRANSLATION), pad, pad + 20.dp.toPx(), width * .8f, 2.dp.toPx())
    bar(palette.accent, pad, size.height - pad - 7.dp.toPx(), 13.dp.toPx(), 7.dp.toPx())
}

/** The same paper large enough to see how it reads: three ayat with their translation, the middle one being recited, with its word lit and a hairline of the gold between them. */
internal fun DrawScope.drawLargePage(palette: ThemePalette) {
    drawRect(palette.paper)
    val pad = 14.dp.toPx()
    val width = size.width - pad * 2
    val thick = 6.dp.toPx()
    val thin = 3.dp.toPx()
    for (ayah in 0..2) {
        val top = 18.dp.toPx() + ayah * AYAH.toPx()
        if (ayah == 1) {
            val inset = 6.dp.toPx()
            drawRoundRect(palette.accent.copy(alpha = RECITED), Offset(inset, top - 9.dp.toPx()), Size(size.width - inset * 2, AYAH.toPx() - 5.dp.toPx()), CornerRadius(8.dp.toPx()))
        }
        bar(palette.ink, size.width - pad - width, top, width, thick)
        val second = top + 12.dp.toPx()
        if (ayah == 1) {
            bar(palette.accent, size.width - pad - width * .30f, second, width * .30f, thick)
            bar(palette.ink, size.width - pad - width * .66f, second, width * .31f, thick)
        } else bar(palette.ink, size.width - pad - width * .55f, second, width * .55f, thick)
        bar(palette.ink.copy(alpha = TRANSLATION), pad, top + 26.dp.toPx(), width * .86f, thin)
        bar(palette.ink.copy(alpha = TRANSLATION), pad, top + 34.dp.toPx(), width * .5f, thin)
        if (ayah == 1) continue
        val line = top + (if (ayah == 0) 45 else -13).dp.toPx()
        drawLine(palette.gold.copy(alpha = .6f), Offset(pad, line), Offset(size.width - pad, line), 1.dp.toPx())
    }
}

private fun DrawScope.bar(color: Color, left: Float, top: Float, width: Float, height: Float) = drawRoundRect(color, Offset(left, top), Size(width, height), CornerRadius(height / 2))

private val AYAH = 56.dp
private const val TRANSLATION = .45f
private const val RECITED = .12f
