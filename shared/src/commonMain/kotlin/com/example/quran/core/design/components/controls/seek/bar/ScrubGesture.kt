package com.example.quran.core.design.components.controls.seek.bar

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope

/**
 * The drag of a seek bar that has a ruler: a finger that comes down on the bar and moves, in any direction. Both ways count on purpose: a bar that listened to the sideways drag alone would let the sheet
 * behind it take a finger that goes up first (the sheet follows a pull and closes), and going up is how the ruler zooms in ([ScrubGear]). Only a finger that comes down on the bar itself is ever taken, so
 * a pull on any other part of the sheet still closes it.
 *
 * [begin] says where a finger that came down at [x] (pixels) starts, [steer] where a move of dx across and a finger [lift] pixels above the middle of the bar takes it, and [onChange] is told each
 * time it moves. [onEnd] gets the last position when the finger lets go, and null when the drag was taken away from us (a cancel, or the bar leaving the screen): the caller then puts everything back
 * and moves nothing. The distance the finger needed to cover to become a drag is part of the move, not lost, because on a bar of 286 steps those few dp are several of them.
 *
 * [sideways] is for a slide over something that is not a bar (the player bar, [slideSeek]): only a finger that first moves sideways is taken, so a tap and a finger going up stay with what is under
 * it, and its lift is counted from where it came down, since there is no bar whose middle it could be counted from.
 */
internal suspend fun PointerInputScope.detectScrub(
    begin: (x: Float) -> Float,
    steer: (position: Float, dx: Float, lift: Float) -> Float,
    onChange: (position: Float, lift: Float) -> Unit,
    onEnd: (position: Float?) -> Unit,
    sideways: Boolean = false,
    cancelAt: ((Offset) -> Boolean)? = null,
) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    val first = if (sideways) {
        awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
    } else {
        awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
    } ?: return@awaitEachGesture
    val liftFrom = if (sideways) down.position.y else size.height / 2f
    var position = begin(down.position.x)
    var last = down.position
    var cancelling = false
    fun follow(change: PointerInputChange) {
        val lift = liftFrom - change.position.y
        val overCancel = cancelAt?.invoke(change.position) == true
        // Resume from the last preview, without adding the distance travelled to and from Cancel.
        if (!overCancel && !cancelling) position = steer(position, change.position.x - last.x, lift)
        cancelling = overCancel
        last = change.position
        onChange(position, lift)
    }
    follow(first)
    var lifted = false
    try {
        lifted = drag(first.id) { change ->
            follow(change)
            change.consume()
        }
    } finally {
        // Also when the coroutine is cancelled under the finger: the bar must never stay held.
        onEnd(if (lifted && !cancelling) position else null)
    }
}
