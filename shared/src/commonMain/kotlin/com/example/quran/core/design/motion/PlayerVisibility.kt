package com.example.quran.core.design.motion

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalAccessibilityManager
import kotlinx.coroutines.delay

/** Whether the controls of a full-screen player rest ([quiet]): the adhan and the recitation both leave the scene alone after a while. A call opens on the landscape; a player that was opened by hand starts with its controls in view. */
@Stable
internal class PlayerVisibility(startQuiet: Boolean) {
    var quiet by mutableStateOf(startQuiet)
        internal set
    var touching by mutableStateOf(false)
        private set
    var keyboard by mutableStateOf(false)
        private set
    var interaction by mutableIntStateOf(0)
        private set

    fun reveal() {
        quiet = false
        interaction++
    }

    val observe = Modifier.onPreviewKeyEvent { keyboard = true; reveal(); false }
        .pointerInput(this) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                keyboard = false
                touching = true
                try {
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                    } while (event.changes.any { it.pressed })
                } finally {
                    touching = false
                    reveal()
                }
            }
        }
}

@Composable
internal fun rememberPlayerVisibility(held: Boolean, startQuiet: Boolean = false): PlayerVisibility {
    val controls = remember { PlayerVisibility(startQuiet) }
    val timeout = LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(
        2800L, containsIcons = true, containsText = true, containsControls = true) ?: 2800L
    val pinned = held || controls.touching || controls.keyboard
    LaunchedEffect(pinned, controls.interaction, timeout) {
        if (pinned) controls.quiet = false
        else {
            delay(timeout)
            controls.quiet = true
        }
    }
    return controls
}
