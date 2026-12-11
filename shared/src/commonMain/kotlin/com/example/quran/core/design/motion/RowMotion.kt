package com.example.quran.core.design.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset

/**
 * How a row of a lazy list comes, goes and moves: a new row fades in, a removed one fades away, and the rows below it close the gap
 * by gliding up instead of jumping, all at the pace of [motionSpec]. With less motion asked for the rows change at once. The row
 * needs a stable key in `item` or `items`, or the list cannot tell which row left.
 */
@Composable
fun LazyItemScope.rowMotion(): Modifier {
    if (LocalSystemReducesMotion.current) return Modifier
    return Modifier.animateItem(
        fadeInSpec = motionSpec<Float>(Motion.STANDARD_MILLIS),
        placementSpec = motionSpec<IntOffset>(Motion.STANDARD_MILLIS),
        fadeOutSpec = motionSpec<Float>(Motion.QUICK_MILLIS),
    )
}
