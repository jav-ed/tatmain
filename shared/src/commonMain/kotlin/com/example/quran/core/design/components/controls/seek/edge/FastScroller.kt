package com.example.quran.core.design.components.controls.seek.edge

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.cards.paper
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.language.words.SharedControlsText
import kotlinx.coroutines.launch

/** The test tag of the strip along the right edge that a finger grabs, see [FastScroller]. */
val FAST_SCROLLER_TAG: String get() = SharedControlsText.quickScroll

private val StripWidth = 40.dp
private val ThumbWidth = 6.dp
private val HeldThumbWidth = 10.dp
private val ThumbHeight = 56.dp

/**
 * The quick scroll of a long list (feature N12): while the reader moves the list, a thumb shows on the right edge where the
 * reader is in it. A finger on the edge, anywhere along it, takes the thumb and drags the list to that place, and a bubble
 * beside the thumb names the place ([label] gets the index of the first visible item and says "Surah 67").
 * It fades away a moment after the list stands still, and the edge is only caught while the thumb shows, so
 * swiping the list is never in its way. A list that fits on the screen has none. The reader has its own thumb, bounded by the surah in view ([EdgeSlider]).
 *
 * Put it in the [Box] that holds the list. The thumb is where the list is by item, which is as exact as items are
 * alike in height, and that suits a list of surahs well enough to find a place.
 */
@Composable
fun BoxScope.FastScroller(listState: LazyListState, label: (firstVisibleIndex: Int) -> String, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    val visible = rememberEdgeShown(listState, dragging)
    var stripHeight by remember { mutableStateOf(0) }

    val info = listState.layoutInfo
    val itemCount = info.totalItemsCount
    val visibleCount = info.visibleItemsInfo.size
    // How many items the first visible one can be at most: after that the list is at its end.
    val lastFirst = itemCount - visibleCount
    // The drag reads these when it moves, not when it starts: the count of visible items changes while the list jumps,
    // and a gesture handler keyed on it would restart under the finger and lose the drag.
    val latestLastFirst by rememberUpdatedState(lastFirst)
    val latestStripHeight by rememberUpdatedState(stripHeight)
    // While the finger holds the thumb it sits where the finger is, however the list settles under it.
    var fingerFraction by remember { mutableStateOf(0f) }
    if (lastFirst <= 0 || !(listState.canScrollForward || listState.canScrollBackward)) return

    val first = listState.firstVisibleItemIndex
    val firstSize = info.visibleItemsInfo.firstOrNull()?.size?.coerceAtLeast(1) ?: 1
    val listFraction = ((first + listState.firstVisibleItemScrollOffset.toFloat() / firstSize) / lastFirst).coerceIn(0f, 1f)
    val fraction = if (dragging) fingerFraction else listFraction
    val thumbPx = with(LocalDensity.current) { ThumbHeight.toPx() }
    val thumbTop = (fraction * (stripHeight - thumbPx).coerceAtLeast(0f)).toInt()
    val colors = QuranTheme.colors

    // The edge catches a finger only while the thumb is there, so the list can be swiped right to its edge the rest of the time.
    val grab = if (visible) {
        Modifier.pointerInput(Unit) {
            fun jumpTo(y: Float) {
                fingerFraction = (y / latestStripHeight.coerceAtLeast(1)).coerceIn(0f, 1f)
                val target = (fingerFraction * latestLastFirst).toInt()
                scope.launch { listState.scrollToItem(target) }
            }
            detectEdgeDrag(onStart = { _, _ -> dragging = true }, onMove = { at, _ -> jumpTo(at.y) }, onEnd = { dragging = false })
        }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .width(StripWidth)
            .onSizeChanged { stripHeight = it.height }
            .testTag(FAST_SCROLLER_TAG)
            .semantics { contentDescription = FAST_SCROLLER_TAG }
            .then(grab),
    ) {
        EdgeFade(visible, Modifier.align(Alignment.TopEnd).offset { IntOffset(0, thumbTop) }.padding(end = Spacing.xs)) {
            Box(Modifier.width(if (dragging) HeldThumbWidth else ThumbWidth).height(ThumbHeight).clip(RoundedCornerShape(5.dp)).background(colors.accent))
        }
    }
    // The bubble sits beside the thumb, on the list's side of the strip, so a thumb under a finger does not hide it.
    EdgeFade(dragging, Modifier.align(Alignment.TopEnd).offset { IntOffset(0, thumbTop) }.padding(end = StripWidth + Spacing.xs)) {
        Box(Modifier.height(ThumbHeight), contentAlignment = Alignment.CenterEnd) {
            Box(Modifier.paper(ControlStyle.standard).padding(horizontal = Spacing.m, vertical = Spacing.s)) {
                QuranText(label(first), QuranTheme.typography.label, color = colors.text)
            }
        }
    }
}

// Fades in and out, except for a reader whose device asks for less motion, who gets it appear and vanish at once. Shared with the reader's edge slider.
@Composable
internal fun EdgeFade(visible: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    if (LocalSystemReducesMotion.current) {
        if (visible) Box(modifier) { content() }
    } else {
        AnimatedVisibility(visible = visible, modifier = modifier, enter = fadeIn(), exit = fadeOut()) { content() }
    }
}
