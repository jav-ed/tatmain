package com.example.quran.core.design.components.controls.seek.lens

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Where a finger has steered a seek bar to, as state that the layout and the drawing read and the composition does not. [position] (a fraction of a step) and [liftDp] (how high the finger is above the middle
 * of the bar) change at every move of the finger, which is at every frame of a drag, and a change of them composes nothing: the thumb, the played part of the track and the lens are placed and drawn from them.
 * [holding] changes twice in a drag (the finger comes, the finger goes) and is the one the composition reads: the thumb grows, the lens comes and goes. After the finger has gone the last place and height
 * stay, so the lens that fades out still shows where the finger was. A move allocates nothing (an object made anew for each move was what the bar did before, and it composed the bar, the lens and its
 * figures at every frame: Design/Navigation/ayah_Scrubber.md, "What a move costs").
 */
@Stable
internal class ScrubState {
    var holding by mutableStateOf(false)
        private set
    var position by mutableFloatStateOf(0f)
        private set
    var liftDp by mutableFloatStateOf(0f)
        private set

    /** The finger is on the bar at [position] and [liftDp] above its middle. */
    fun hold(position: Float, liftDp: Float) {
        this.position = position
        this.liftDp = liftDp
        holding = true
    }

    /** The finger has gone (it let go, or it was taken away); the last place stays for the lens to fade out on. */
    fun release() {
        holding = false
    }
}
