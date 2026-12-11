package com.example.quran.core.design.layout

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo

/**
 * True when the window is wide enough for two columns of text: a tablet, a phone turned on its side, a desktop
 * window (feature Q4). It follows the window, so a turned phone or a resized window changes it at once.
 */
@Composable
fun isWideScreen(): Boolean {
    val widthPx = LocalWindowInfo.current.containerSize.width
    return widthPx / LocalDensity.current.density >= Spacing.wideScreenFrom.value
}

/**
 * True when the window is narrower than the common phone ([Spacing.narrowScreenBelow], 360 dp): a layout that is tight at 360 dp gives up what it can there, as it does at the larger text sizes ([isLargeText]).
 * It follows the window like [isWideScreen].
 */
@Composable
fun isNarrowScreen(): Boolean {
    val widthPx = LocalWindowInfo.current.containerSize.width
    return widthPx / LocalDensity.current.density < Spacing.narrowScreenBelow.value
}
