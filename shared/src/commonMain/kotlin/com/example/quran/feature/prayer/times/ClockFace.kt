package com.example.quran.feature.prayer.times

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * A time as [TimeText.clockText][com.example.quran.core.time.TimeText.clockText] writes it, with the AM or PM of a 12-hour clock in [suffixSize] so that the figure stays on one
 * line. The text is still the one string, "6:01 PM", for a reader of the screen and for a test.
 */
fun clockFace(time: String, suffixSize: TextUnit): AnnotatedString {
    val parts = time.split(" ")
    require(parts.size in 1..2) { "A time reads like 18:01 or 6:01 PM, not '$time'" }
    return buildAnnotatedString {
        append(parts[0])
        if (parts.size == 2) withStyle(SpanStyle(fontSize = suffixSize, letterSpacing = 0.sp)) { append(" ${parts[1]}") }
    }
}
