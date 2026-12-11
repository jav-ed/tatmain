package com.example.quran.feature.reader.list

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Two fingers pinching or spreading report their zoom to [onZoom] after every move: a factor close to 1, above 1 when the
 * fingers spread. One finger is left alone, so scrolling and holding an ayah work as before. From the moment a second finger
 * lands until the last one lifts, every event is consumed here: the list does not scroll, and the hold or tap the first finger
 * began on an ayah is cancelled instead of marking it under the pinch (owner, 2026-12-03).
 */
fun Modifier.pinchToZoom(onZoom: (factor: Float) -> Unit): Modifier = composed {
    // Every zoom step changes the settings and so builds a new lambda. Keyed on it, the gesture would restart in the middle of
    // the pinch and wait for a new first finger: the pinch stopped after one step. So the key is fixed and the newest lambda is read.
    val latest by rememberUpdatedState(onZoom)
    pointerInput(Unit) {
        awaitEachGesture {
            // Initial pass: the pinch is seen before the list and the ayah get the events. Nothing is consumed until a second finger is down.
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var pinching = false
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.count { it.pressed } >= 2) pinching = true
                if (!pinching) continue
                if (event.changes.size >= 2) {
                    val zoom = event.calculateZoom()
                    if (zoom != 1f) latest(zoom)
                }
                // Also the lift of the last finger: one finger left after a pinch must not become a scroll or a tap.
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
}
