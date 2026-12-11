package com.example.quran.core.design.components.controls.seek.edge

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope

/**
 * A finger on an edge that moves up or down: it begins once it has gone the touch slop up or down ([onStart] with where it came down, in the strip's own pixels), then every move goes to [onMove]
 * (any direction, the strip's own pixels, also outside the strip; with the time of the event, so the speed of the finger can be told) until it lifts or is taken away ([onEnd] with true for a lift). A tap and a finger that goes sideways first are left to what is under it.
 */
internal suspend fun PointerInputScope.detectEdgeDrag(onStart: (at: Offset, millis: Long) -> Unit, onMove: (at: Offset, millis: Long) -> Unit, onEnd: (lifted: Boolean) -> Unit) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    val first = awaitVerticalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() } ?: return@awaitEachGesture
    onStart(down.position, down.uptimeMillis)
    onMove(first.position, first.uptimeMillis)
    var lifted = false
    try {
        lifted = drag(first.id) { change ->
            change.consume()
            onMove(change.position, change.uptimeMillis)
        }
    } finally {
        // Also when the coroutine is cancelled under the finger: the edge must never stay held.
        onEnd(lifted)
    }
}
