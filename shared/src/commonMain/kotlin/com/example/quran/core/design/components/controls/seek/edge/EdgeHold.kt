package com.example.quran.core.design.components.controls.seek.edge

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * A finger on the reader's edge, as the thumb, the track and the lens read it. What changes at every move ([step], [fingerY], [position]) is read only where nothing is composed (layout and drawing),
 * so a move composes nothing; what changes seldom ([holding], [fine], [atEnd]) is composed.
 */
@Stable
internal class EdgeHold {
    var holding by mutableStateOf(false)
        private set

    /** True in the slow gear of [EdgeSteer]: the lens shows twenty ayat, one mark for each. */
    var fine by mutableStateOf(true)

    /** True while the finger stands at the first or the last ayah. */
    var atEnd by mutableStateOf(false)

    /** The step the finger is at, as the reader is told it. */
    var step by mutableIntStateOf(0)

    /** Where the finger is in steps, unrounded: the zoomed ruler glides with it. */
    var position by mutableFloatStateOf(0f)

    /** The finger's height in the box of the edge, in pixels. */
    var fingerY by mutableFloatStateOf(0f)

    // The steps of the drag under way: fixed when it begins, so a new surah coming into view under the finger does not change them.
    var min by mutableIntStateOf(1)
        private set
    var max by mutableIntStateOf(2)
        private set

    fun begin(min: Int, max: Int) {
        this.min = min
        this.max = max
        holding = true
    }

    fun release() {
        holding = false
        atEnd = false
    }
}
