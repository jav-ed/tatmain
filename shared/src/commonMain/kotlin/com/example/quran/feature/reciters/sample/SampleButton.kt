package com.example.quran.feature.reciters.sample

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.PlayRing
import com.example.quran.core.design.components.controls.PlayRingState

/**
 * The round button that lets the reader hear a short recitation of a reciter before choosing the voice (feature A5): the shared [PlayRing], with the few files of the sample on their way
 * as its filling ring. A reciter that cannot be heard here has no button at all. [onDeep] is for the deep card of a page, where the accent is the card itself.
 */
@Composable
fun SampleButton(state: SampleState, reciterName: String, onPress: () -> Unit, modifier: Modifier = Modifier, onDeep: Boolean = false) {
    if (state == SampleState.Unavailable) return
    SampleMark(
        state,
        modifier.semantics { contentDescription = sampleDescription(state, reciterName) }
            .clickable(enabled = state !is SampleState.Getting, role = Role.Button, onClick = onPress),
        onDeep,
    )
}

/** The same ring without an action, for a complete labelled action that owns its one click target. */
@Composable
internal fun SampleMark(state: SampleState, modifier: Modifier = Modifier, onDeep: Boolean = false) {
    val ring = when (state) {
        SampleState.Unavailable -> return
        SampleState.Ready -> PlayRingState.Ready
        SampleState.Playing -> PlayRingState.Playing
        is SampleState.Getting -> PlayRingState.Getting(state.fraction)
        is SampleState.Problem -> PlayRingState.Problem
    }
    PlayRing(ring, modifier, onDeep)
}

internal fun sampleDescription(state: SampleState, reciterName: String): String = when (state) {
    SampleState.Playing -> "Stop the recitation of $reciterName"
    is SampleState.Getting -> "Getting the recitation of $reciterName"
    is SampleState.Problem -> "Try again to hear $reciterName"
    else -> "Hear a short recitation by $reciterName"
}
