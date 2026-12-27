package com.example.quran.feature.reciters.sample

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.buttons.PlayRing
import com.example.quran.core.design.components.controls.buttons.PlayRingState
import com.example.quran.core.language.words.PlayerRecitersText

/**
 * The round button that lets the reader hear a short recitation of a reciter before choosing the voice (feature A5): the shared [PlayRing], with the few files of the sample on their way
 * as its filling ring. A reciter that cannot be heard here has no button at all.
 */
@Composable
fun SampleButton(state: SampleState, reciterName: String, onPress: () -> Unit, modifier: Modifier = Modifier, onStage: Boolean = false) {
    if (state == SampleState.Unavailable) return
    SampleMark(
        state,
        modifier.semantics { contentDescription = sampleDescription(state, reciterName) }
            .clickable(enabled = state !is SampleState.Getting, role = Role.Button, onClick = onPress),
        onStage,
    )
}

@Composable
private fun SampleMark(state: SampleState, modifier: Modifier, onStage: Boolean) {
    val ring = when (state) {
        SampleState.Unavailable -> return
        SampleState.Ready -> PlayRingState.Ready
        SampleState.Playing -> PlayRingState.Playing
        is SampleState.Getting -> PlayRingState.Getting(state.fraction)
        is SampleState.Problem -> PlayRingState.Problem
    }
    PlayRing(ring, modifier, onStage)
}

internal fun sampleDescription(state: SampleState, reciterName: String): String = when (state) {
    SampleState.Playing -> PlayerRecitersText.stopSample(reciterName)
    is SampleState.Getting -> PlayerRecitersText.gettingSample(reciterName)
    is SampleState.Problem -> PlayerRecitersText.retrySample(reciterName)
    else -> PlayerRecitersText.hearSample(reciterName)
}
