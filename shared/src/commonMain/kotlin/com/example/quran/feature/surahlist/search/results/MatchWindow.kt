package com.example.quran.feature.surahlist.search.results

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.fadeEdges
import kotlin.math.roundToInt

// The lines that are seen, and how many of them stand before the first match. A text of one line more is shown whole: hiding a single line helps nobody.
private const val LINES = 5
private const val LINES_BEFORE = 2
private val FADE = 20.dp

/**
 * A long text through a window of a few lines around its first match, so one explanation of a page's length does not push all other results away. The text is whole and unchanged behind the window and fades
 * at an edge that has more beyond it; a screen reader reads all of it, and opening the result shows it in full.
 */
@Composable
internal fun MatchWindow(text: String, ranges: List<IntRange>, style: TextStyle) {
    // Written by the text while it is measured and read right after it in the same pass.
    val laid = remember { arrayOfNulls<TextLayoutResult>(1) }
    var more by remember { mutableStateOf(false to false) }
    Layout(
        content = { MatchedText(text, ranges, style, onLaidOut = { laid[0] = it }) },
        modifier = Modifier.clipToBounds().graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
            drawContent()
            fadeEdges(if (more.first) 1f else 0f, if (more.second) 1f else 0f, FADE.toPx())
        },
    ) { measurables, constraints ->
        val whole = measurables.single().measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        val lines = checkNotNull(laid[0]) { "The text of a result was measured without its lines" }
        if (lines.lineCount <= LINES + 1) {
            more = false to false
            return@Layout layout(whole.width, whole.height) { whole.place(0, 0) }
        }
        val first = (lines.getLineForOffset(ranges.first().first) - LINES_BEFORE).coerceIn(0, lines.lineCount - LINES)
        val top = lines.getLineTop(first).roundToInt()
        val height = lines.getLineBottom(first + LINES - 1).roundToInt() - top
        more = (first > 0) to (first + LINES < lines.lineCount)
        layout(whole.width, height) { whole.place(0, -top) }
    }
}
