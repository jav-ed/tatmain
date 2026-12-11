package com.example.quran.core.design.layout

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp

/**
 * Ends the layout [after] the baseline of its last line of text. A large figure sits in a line box taller than its digits (a font keeps room under the baseline for descenders),
 * and what stands under it then looks a hand's width away. The text is drawn whole; only the height it reports is shorter.
 */
fun Modifier.endAtBaseline(after: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val baseline = placeable[LastBaseline]
    check(baseline != AlignmentLine.Unspecified) { "endAtBaseline is for text, and this content has no baseline" }
    layout(placeable.width, baseline + after.roundToPx()) { placeable.place(0, 0) }
}
