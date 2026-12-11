package com.example.quran.feature.reader.list

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.model.AyahRef

/**
 * The reader follows the recitation: when the recited ayah ([current]) changes it is brought into view unless it already is, and a finger on the list is never fought. A surah that was started by
 * something else than the reader, and is not in the list, is not followed (the banner offers it). When the player goes on by itself ([held]) into the surah after the last one in the list, that surah
 * comes into the list, so the follow can reach it.
 */
@Composable
internal fun FollowRecitation(listState: LazyListState, window: ReaderWindowState, held: AyahRef?, current: AyahRef?) {
    val heldSurah = held?.surah
    var previousHeldSurah by remember { mutableStateOf(heldSurah) }
    LaunchedEffect(heldSurah) {
        val before = previousHeldSurah
        previousHeldSurah = heldSurah
        val now = window.sections
        if (before != null && heldSurah != null && heldSurah == now.lastSurah + 1 && before in now.firstSurah..now.lastSurah) window.extend(heldSurah)
    }
    val reducedMotion = LocalSystemReducesMotion.current
    // Prepending is a viewport-preserving operation, not a new recitation event. Only a changed ayah or a forward player extension triggers follow.
    LaunchedEffect(current, window.sections.lastSurah) {
        val ref = current ?: return@LaunchedEffect
        val sections = window.sections
        val index = sections.indexOf(ref) ?: return@LaunchedEffect
        // The first ayah of a surah brings its header with it, so the surah arrives as it does when it is opened.
        val target = checkNotNull(sections.topItemFor(ref)) { "$ref has an item index but no top item" }
        if (!listState.isScrollInProgress && !(listState.isFullyVisible(target) && listState.isFullyVisible(index))) listState.travelToTop(target, reducedMotion)
    }
}

/**
 * Brings the item at [target] to the top of the list the way the reader follows the recitation: a slow, eased travel
 * (see [Motion.TRAVEL_MILLIS]), or at once when the device asks for less motion. An item that is on screen, or the one
 * right after the last one on screen, is reached by that travel. One further away is far for a page to glide, so the list's
 * own scroll animation takes it there.
 */
suspend fun LazyListState.travelToTop(target: Int, reducedMotion: Boolean) {
    if (reducedMotion) return scrollToItem(target)
    val visible = layoutInfo.visibleItemsInfo
    val distance = when {
        visible.any { it.index == target } -> visible.first { it.index == target }.offset
        visible.lastOrNull()?.index == target - 1 -> visible.last().let { it.offset + it.size + layoutInfo.mainAxisItemSpacing }
        else -> return animateScrollToItem(target)
    }
    animateScrollBy(distance.toFloat(), tween(Motion.TRAVEL_MILLIS, easing = FastOutSlowInEasing))
}

/** Whether the item at [index] lies completely inside the list's viewport. */
fun LazyListState.isFullyVisible(index: Int): Boolean {
    val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return false
    return item.offset >= 0 && item.offset + item.size <= layoutInfo.viewportEndOffset
}
