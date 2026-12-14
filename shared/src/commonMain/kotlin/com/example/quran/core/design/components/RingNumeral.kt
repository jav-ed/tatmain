package com.example.quran.core.design.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.layout.AtMostTextScale
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.components.text.QuranText

/**
 * A number in a thin gold ring: the quiet marker of a place in a list (a surah, a juz, a page). It is the calm cousin of the [StarBadge], which the reader keeps for the ayat because
 * the printed Mushaf marks them that way; a list that is all markers, 114 of them, is calmer with a ring (the star was named overused by the owner on 2026-10-11).
 * The number is set in the voice face with figures of one height, and is shown as given. The ring is a drawing of a fixed size, so its number grows at most 1.15 times with the system text (a
 * number of two digits at twice the size touched the ring).
 */
@Composable
fun RingNumeral(number: String, modifier: Modifier = Modifier, symbol: (@Composable () -> Unit)? = null) {
    val colors = QuranTheme.colors
    Box(modifier.size(SIZE).border(HAIRLINE, colors.ornament, CircleShape), contentAlignment = Alignment.Center) {
        if (symbol != null) {
            symbol()
        } else {
            // Leave room inside the ring for three digits even at the largest text size.
            val size = if (number.length >= 3) 12.sp else 15.sp
            AtMostTextScale(MAX_TEXT_SCALE) {
                QuranText(number, QuranTheme.typography.figure.copy(fontSize = size, lineHeight = 18.sp), color = colors.ornamentText, maxLines = 1)
            }
        }
    }
}

private val SIZE = 36.dp
private const val MAX_TEXT_SCALE = 1.15f
