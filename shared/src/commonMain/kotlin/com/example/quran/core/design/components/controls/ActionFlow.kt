package com.example.quran.core.design.components.controls

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.example.quran.core.design.layout.Spacing

/**
 * A row of quiet actions that goes on under itself where it does not fit, and keeps the words of the first action of every line on the margin, as a [TextButton] does that stands at the start of a column.
 * Every child carries [room] around its words (a text button does): the first child of a line is pulled back by it, so its words sit on the margin and its touch area reaches into the margin, and the others
 * follow edge to edge, because the room of two neighbours is already the space between their words. A [FlowRow][androidx.compose.foundation.layout.FlowRow] cannot do this, it does not know which child
 * begins a line, so a button that wraps would stand in from the margin. A child wider than a line wraps its own words.
 */
@Composable
fun ActionFlow(modifier: Modifier = Modifier, room: Dp = Spacing.m, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        require(constraints.hasBoundedWidth) { "An ActionFlow needs a width to go on under itself in, and it was laid out with an unbounded width" }
        val pull = room.roundToPx()
        // A line reaches from the pulled-back margin on one side to the room beyond the margin on the other.
        val lineWidth = constraints.maxWidth + 2 * pull
        val lines = mutableListOf<MutableList<Placeable>>()
        var used = 0
        for (measurable in measurables) {
            val placeable = measurable.measure(Constraints(maxWidth = lineWidth))
            if (lines.isEmpty() || used + placeable.width > lineWidth) {
                lines.add(mutableListOf())
                used = 0
            }
            lines.last().add(placeable)
            used += placeable.width
        }
        val lineHeights = lines.map { line -> line.maxOf { it.height } }
        layout(constraints.maxWidth, lineHeights.sum()) {
            var top = 0
            lines.forEachIndexed { number, line ->
                var start = -pull
                for (placeable in line) {
                    placeable.placeRelative(start, top + (lineHeights[number] - placeable.height) / 2)
                    start += placeable.width
                }
                top += lineHeights[number]
            }
        }
    }
}
