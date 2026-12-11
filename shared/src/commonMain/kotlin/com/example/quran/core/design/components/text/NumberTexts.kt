package com.example.quran.core.design.components.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import com.example.quran.core.cache.LazyTable

/**
 * The text of each whole number from [first] to [last] in one [style], laid out the first time that number is asked for and kept for as long as the caller stays on screen; draw one with
 * `drawText(texts[number], ...)`. It is for a `Canvas` that draws numbers at every frame (the ruler of a seek bar): drawing a layout that exists costs nothing, and laying one out is the costliest thing
 * such a frame could do. A new style, range, density or text direction makes a new, empty table, so a layout of the old ones is never drawn. The layouts are made on the phone while the screen is used and
 * go with it ([LazyTable], Project_Manag/Docs/Architecture/device_Caches.md); a table holds at most one layout for each number of its range.
 */
@Composable
fun rememberNumberTexts(style: TextStyle, first: Int, last: Int): LazyTable<TextLayoutResult> {
    // The table keeps every layout it makes, so the measurer's own cache (one entry here, its smallest) would only look the same texts up a second time.
    val measurer = rememberTextMeasurer(cacheSize = 1)
    return remember(measurer, style, first, last) { LazyTable(first, last) { number -> measurer.measure(number.toString(), style) } }
}
