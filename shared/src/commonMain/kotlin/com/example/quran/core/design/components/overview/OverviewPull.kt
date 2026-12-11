package com.example.quran.core.design.components.overview

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

/**
 * Lets a sheet and the scrolling content in it share one finger. The content scrolls first; what it cannot use because it is at its end goes to the sheet. Going the way back, that takes
 * the sheet back, so a pull on the content closes the sheet like a pull on its grip or on the dim area does ([OverviewSlides]). Going on the way the sheet came in, the sheet is fully open already,
 * so it is pulled on towards its full page, and it follows the finger as it grows. While the sheet is held part of the way back (or pulled on), a finger that turns undoes that first, before the
 * content moves, and lifting the finger settles the sheet by where it is and how fast the finger was. A fling that the content has left over at its end opens nothing: only a finger that was down
 * on it does. The scrolling child takes the whole touch, so the screen's one finger ([overviewFinger]) never sees a drag that starts on it: this is the sheet's way to get its share. [fromBottom]
 * says which way closes the sheet (down for one from the bottom, up for one from the top); how deep the sheet is and how far it can grow are what its frame reported to [slides].
 */
internal class OverviewPull(
    private val slides: OverviewSlides<*>,
    fromBottom: Boolean,
    private val spec: FiniteAnimationSpec<Float>,
) : NestedScrollConnection {
    // Down is positive on the screen: +1 turns a movement of the finger into how far it takes the sheet back.
    private val towardsClosed = if (fromBottom) 1f else -1f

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
        val back = available.y * towardsClosed
        if (back == 0f) return Offset.Zero
        val used = slides.closeDrag(back, slides.reportedExtent, slides.reportedReach)
        return Offset(0f, used * towardsClosed)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        // A sheet that stands open and was not pulled on leaves the fling to its content.
        if (slides.progress >= 1f && slides.pulled <= 0f) return Velocity.Zero
        slides.releaseClose(spec, openingSpeed = -available.y * towardsClosed)
        return available
    }
}
