package com.example.quran.feature.personal.goals

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.loading.ProgressRosette
import com.example.quran.core.design.components.loading.RosetteMood
import com.example.quran.core.design.motion.motionSpec

/** The name a check finds the celebration by. The rosette is only a picture, it has no words for a screen reader: the line under it says it. */
internal const val CELEBRATION_TAG = "celebration"

/**
 * Whether to celebrate now: the reader chose to ([enabled]), and the day or the goal became done while this page was open, by the reader's own
 * hand. A page that is opened with the day already done does not celebrate again, and a reader who did not choose it never sees it.
 */
@Composable
internal fun rememberCelebrating(enabled: Boolean, doneNow: Boolean): Boolean {
    val doneWhenOpened = remember { doneNow }
    return enabled && doneNow && !doneWhenOpened
}

/**
 * The celebration of a finished reading day or goal (an option, off unless the reader switched it on): the same rosette as the end of a download, which
 * fills, sends out its two soft rings once and draws its tick, in silence. With less motion asked for it simply stands there, filled and ticked.
 */
@Composable
internal fun DayCelebration() {
    // The room for the rosette opens gently, so the words and buttons under it glide down instead of jumping.
    val opening = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(opening, enter = expandVertically(motionSpec()) + fadeIn(motionSpec())) {
        Box(Modifier.fillMaxWidth().height(CELEBRATION_HEIGHT).testTag(CELEBRATION_TAG), contentAlignment = Alignment.Center) {
            ProgressRosette(RosetteMood.Done, fraction = 1f, size = CELEBRATION_STAR_SIZE)
        }
    }
}

private val CELEBRATION_HEIGHT = 144.dp
private val CELEBRATION_STAR_SIZE = 128.dp
