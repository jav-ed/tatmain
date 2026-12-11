package com.example.quran.core.design.components.overview

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import com.example.quran.core.design.gestures.FingerDirection
import kotlin.math.roundToInt

private enum class Part { Content, Grip }

/**
 * The frame of an overview that grows with the finger (owner, 2026-11-02: holding the grip and pulling follows to the full screen, in all four directions). Open, it is as deep as its [content]
 * (and its [grip]) up to [OverviewSlides.SHEET_HEIGHT_SHARE] of the room for a sheet, or the share of the width that a panel takes. A finger that pulls it on past open makes it grow by
 * [OverviewSlides.pulled] pixels, one to one, until it fills the screen. Its content starts at the top of a sheet and the left of a panel, as text does, and keeps the width it had, so the room
 * that grows is paper at its end and nothing reflows while the finger pulls (it ends where the content of a page begins, from whichever side the view came); a content that is longer than the
 * open view (a list) may use that room and shows more of itself. The [grip] stands on the edge that leads back out and follows the finger. A sheet from below (the way [direction] is
 * [FingerDirection.Up]) is not padded by the status bar, so [freeAbove] says how many pixels it leaves free above itself at the most. The frame tells [slides] how deep it is when open and how
 * far it can still grow.
 */
@Composable
internal fun GrowingFrame(
    slides: OverviewSlides<*>,
    direction: FingerDirection,
    freeAbove: Int,
    modifier: Modifier,
    grip: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Layout(
        content = {
            Box(Modifier.layoutId(Part.Content)) { content() }
            Box(Modifier.layoutId(Part.Grip)) { grip() }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val body = measurables.first { it.layoutId == Part.Content }
        val handle = measurables.first { it.layoutId == Part.Grip }
        when (direction) {
            FingerDirection.Up -> sheet(slides, fromBottom = true, freeAbove, body, handle, constraints)
            FingerDirection.Down -> sheet(slides, fromBottom = false, freeAbove, body, handle, constraints)
            FingerDirection.Right -> panel(slides, fromLeft = true, body, handle, constraints)
            FingerDirection.Left -> panel(slides, fromLeft = false, body, handle, constraints)
        }
    }
}

// The finger and the content are on the glass, which does not turn round in a right-to-left layout, so everything is placed by its physical side (place, not placeRelative, which would mirror it).
private fun MeasureScope.sheet(slides: OverviewSlides<*>, fromBottom: Boolean, freeAbove: Int, body: Measurable, handle: Measurable, constraints: Constraints): MeasureResult {
    val width = constraints.maxWidth
    val grip = handle.measure(Constraints.fixedWidth(width))
    val most = (constraints.maxHeight * OverviewSlides.SHEET_HEIGHT_SHARE).roundToInt()
    val whole = constraints.maxHeight - freeAbove
    val pull = slides.pulled
    // The content may be as tall as the open sheet allows plus what the finger has pulled on, so a list shows more of itself; a content that is shorter keeps its height and the rest is paper.
    val room = most - grip.height + minOf(pull, maxOf(whole - most, 0).toFloat()).roundToInt()
    val content = body.measure(Constraints(minWidth = width, maxWidth = width, maxHeight = maxOf(room, 0)))
    val open = minOf(content.height + grip.height, most)
    val reach = maxOf(whole - open, 0)
    slides.reportExtent(open.toFloat())
    slides.reportReach(reach.toFloat())
    val depth = open + minOf(pull, reach.toFloat()).roundToInt()
    return layout(width, depth) {
        if (fromBottom) {
            // The grip is on the top edge, which follows the finger, and the content hangs from it.
            grip.place(0, 0)
            content.place(0, grip.height)
        } else {
            content.place(0, 0)
            grip.place(0, depth - grip.height)
        }
    }
}

private fun MeasureScope.panel(slides: OverviewSlides<*>, fromLeft: Boolean, body: Measurable, handle: Measurable, constraints: Constraints): MeasureResult {
    val height = constraints.maxHeight
    val open = minOf((constraints.maxWidth * OverviewSlides.SIDE_WIDTH_SHARE).roundToInt(), PANEL_MAX_WIDTH.roundToPx())
    val reach = maxOf(constraints.maxWidth - open, 0)
    slides.reportExtent(open.toFloat())
    slides.reportReach(reach.toFloat())
    // The content keeps the width of the open panel, so nothing reflows while the finger pulls.
    val content = body.measure(Constraints.fixed(open, height))
    val grip = handle.measure(Constraints())
    val width = open + minOf(slides.pulled, reach.toFloat()).roundToInt()
    return layout(width, height) {
        content.place(0, 0)
        // A panel from the left grows to the right and its grip is on the right edge; one from the right grows to the left and its grip is on the left edge, which the content hangs from.
        grip.place(if (fromLeft) width - grip.width else 0, (height - grip.height) / 2)
    }
}
