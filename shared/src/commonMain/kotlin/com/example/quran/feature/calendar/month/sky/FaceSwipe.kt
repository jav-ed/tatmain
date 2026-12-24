package com.example.quran.feature.calendar.month.sky

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * The finger that turns the views of the sky. It takes a drag only for a way that has a view: on the first one the way back is left alone, because there it takes the calendar back to the Home.
 * The pager's own finger takes every horizontal drag, also where it has nothing to show, so it is off and this one stands in its place.
 */
@Composable
internal fun Modifier.faceSwipe(pager: PagerState): Modifier {
    val scope = rememberCoroutineScope()
    val forward = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1f else -1f
    val reduced = LocalSystemReducesMotion.current
    return pointerInput(pager, forward, reduced) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val from = pager.currentPage
            val speed = VelocityTracker().apply { addPointerInputChange(down) }
            fun hasView(way: Float) = if (way * forward > 0) from < pager.pageCount - 1 else from > 0
            val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over -> if (hasView(over)) change.consume() } ?: return@awaitEachGesture
            speed.addPointerInputChange(start)
            var travel = 0f
            horizontalDrag(start.id) { change ->
                val step = (change.position.x - change.previousPosition.x) * forward
                speed.addPointerInputChange(change)
                change.consume()
                travel += step
                pager.dispatchRawDelta(step)
            }
            // A quick flick decides by its way, a slow drag by how far it came.
            val velocity = speed.calculateVelocity().x * forward
            val way = if (abs(velocity) > FLICK.toPx()) velocity else if (abs(travel) > size.width * TURNS_AFTER) travel else 0f
            val target = (from + if (way > 0) 1 else if (way < 0) -1 else 0).coerceIn(0, pager.pageCount - 1)
            // The finger went back again before it was lifted: the view it came from stays.
            val settled = if (way * travel < 0) from else target
            scope.launch { if (reduced) pager.scrollToPage(settled) else pager.animateScrollToPage(settled) }
        }
    }
}

// Per second.
private val FLICK = 300.dp
private const val TURNS_AFTER = 0.35f
