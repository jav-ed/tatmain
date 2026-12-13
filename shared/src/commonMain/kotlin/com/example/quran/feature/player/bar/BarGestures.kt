package com.example.quran.feature.player.bar

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** Choose the direction once. A sideways seek can then move up for fine control without opening the menu. */
@Composable
internal fun Modifier.openPlayerOnPull(onOpen: () -> Unit): Modifier {
    val latest by rememberUpdatedState(onOpen)
    return pointerInput(Unit) {
        val threshold = 32.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var pulling = false
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                if (change.id != down.id || change.isConsumed) break
                val delta = change.position - down.position
                if (change.changedToUp()) {
                    if (pulling && -delta.y >= threshold) {
                        change.consume()
                        latest()
                    }
                    break
                }
                if (!pulling) {
                    if (delta.getDistance() < viewConfiguration.touchSlop) continue
                    if (-delta.y <= abs(delta.x)) break
                    pulling = true
                }
                // Cancel the tap underneath, including a press that began on Play or Pause.
                change.consume()
            }
        }
    }
}
