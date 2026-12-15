package com.example.quran.core.design.components.overview

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

/**
 * A full page that scrolls keeps the whole drag, even if it reaches the end halfway through.
 * A new drag at the boundary can dismiss it. Compact sheets still follow a continuous pull
 * from the end of their content to the grip. A fling on its own never moves a page.
 */
internal class OverviewPull(
    private val slides: OverviewSlides<*>,
    fromBottom: Boolean,
    private val spec: FiniteAnimationSpec<Float>,
) : NestedScrollConnection {
    // Down is positive on the screen: +1 turns a movement of the finger into how far it takes the sheet back.
    private val towardsClosed = if (fromBottom) 1f else -1f

    private var scrolledPage = false

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        val back = available.y * towardsClosed
        val undone = when {
            // A finger that turns back from a pull on undoes the pull first.
            back > 0f -> minOf(back, slides.pulled)
            // A finger that goes on lets a sheet that is held back come out again, before the content moves.
            back < 0f -> maxOf(back, -(1f - slides.progress) * slides.reportedExtent)
            else -> 0f
        }
        if (undone == 0f) return Offset.Zero
        slides.closeDrag(undone, slides.reportedExtent, slides.reportedReach)
        return Offset(0f, undone * towardsClosed)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        if (slides.slide?.fullSize == true && consumed.y != 0f) scrolledPage = true
        if (scrolledPage) return Offset.Zero
        val back = available.y * towardsClosed
        if (back == 0f) return Offset.Zero
        val used = slides.closeDrag(back, slides.reportedExtent, slides.reportedReach)
        return Offset(0f, used * towardsClosed)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        scrolledPage = false
        // A sheet that stands open and was not pulled on leaves the fling to its content.
        if (slides.progress >= 1f && slides.pulled <= 0f) return Velocity.Zero
        slides.releaseClose(spec, openingSpeed = -available.y * towardsClosed)
        return available
    }
}
