package com.example.quran.feature.reader.list

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Two fingers pinching or spreading report their zoom to [onZoom] after every move: a factor close to 1, above 1 when the
 * fingers spread. One finger is left alone, so scrolling and holding an ayah work as before. From the moment a second finger
 * lands until the last one lifts, every event is consumed here: the list does not scroll, and the hold or tap the first finger
 * began on an ayah is cancelled instead of marking it under the pinch (owner, 2026-12-03).
 */
internal fun Modifier.pinchToZoom(onFinish: (completed: Boolean) -> Unit, onZoom: (factor: Float) -> Unit): Modifier = composed {
    // Keep pointer input alive through preview recompositions. Only a completed gesture commits the preview.
    val finish by rememberUpdatedState(onFinish)
    val latest by rememberUpdatedState(onZoom)
    pointerInput(Unit) {
        awaitEachGesture {
            // Initial pass: the pinch is seen before the list and the ayah get the events. Nothing is consumed until a second finger is down.
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var pinching = false
            var completed = false
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val pressed = event.changes.count { it.pressed }
                    if (pressed >= 2) {
                        pinching = true
                        val zoom = event.calculateZoom()
                        if (zoom != 1f) latest(zoom)
                    }
                    if (!pinching) continue
                    // Compose sends already-consumed lifts on cancellation. Check before consuming our own.
                    if (pressed == 0) completed = event.changes.any { it.changedToUp() }
                    event.changes.forEach { it.consume() }
                } while (pressed > 0)
            } finally {
                if (pinching) finish(completed)
            }
        }
    }
}
