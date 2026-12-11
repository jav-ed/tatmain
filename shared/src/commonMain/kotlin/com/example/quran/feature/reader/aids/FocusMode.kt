package com.example.quran.feature.reader.aids

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/**
 * Whether the top bar of the reader is shown (the focus mode of feature R13). With [focusMode] off it always is. With it on the bar goes away
 * while the reader reads forward and comes back as soon as they scroll back, and it is always there at the very start of the list. Where the
 * reader opens (a jump to an ayah) is not a scroll, so the bar is shown there until the reader moves.
 */
@Composable
fun rememberTopBarShown(listState: LazyListState, focusMode: Boolean): Boolean {
    var shown by remember { mutableStateOf(true) }
    LaunchedEffect(listState, focusMode) {
        if (!focusMode) {
            shown = true
            return@LaunchedEffect
        }
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }.collect { (index, offset) ->
            shown = when {
                index == 0 && offset == 0 -> true
                listState.lastScrolledBackward -> true
                listState.lastScrolledForward -> false
                else -> shown
            }
        }
    }
    return shown
}

/**
 * The bar that the focus mode can send away, with the room the system's status bar needs left in its place so the text never runs under
 * the clock and the battery. [shown] says whether the bar is there.
 */
@Composable
fun FocusableBar(shown: Boolean, bar: @Composable () -> Unit) {
    val slide = motionSpec<IntSize>()
    val fade = motionSpec<Float>()
    AnimatedVisibility(visible = shown, enter = expandVertically(slide) + fadeIn(fade), exit = shrinkVertically(slide) + fadeOut(fade)) { bar() }
    if (!shown) Box(Modifier.fillMaxWidth().background(QuranTheme.colors.veil).windowInsetsTopHeight(WindowInsets.statusBars))
}
