package com.example.quran.core.design.components.overview

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import kotlinx.coroutines.launch

/**
 * The one finger of a screen with overviews, for the way in and the way back: on the bare screen it brings the overview that [bringing] says for the way it goes (null: that way brings nothing), on
 * an open one (or on the dim area around it) it takes it back ([OverviewSlides]). Put it on the modifier of the box that fills the screen, so it sees the touches that no child takes; a scrolling child
 * hands on what it cannot use ([OverviewPull]). A drag that starts in a strip the system keeps for its own gestures (Back, the shade, home) is not ours: it is told by where the finger came down.
 * The speed of the finger decides a quick flick, as in a sheet, and the view glides on with it. [onBringing] is told once by a finger that has chosen a way that brings something, so the screen can note that the reader has found the
 * gesture. [overviewFinger] asks for the latest [bringing], [onBringing] and [spec] each time, so a screen may make them again on every recomposition.
 */
@Composable
fun <K : Any> Modifier.overviewFinger(slides: OverviewSlides<K>, spec: FiniteAnimationSpec<Float>, bringing: (FingerDirection) -> K?, onBringing: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val gestures = WindowInsets.systemGestures
    val currentSpec by rememberUpdatedState(spec)
    val currentBringing by rememberUpdatedState(bringing)
    val currentOnBringing by rememberUpdatedState(onBringing)
    val reduced by rememberUpdatedState(LocalSystemReducesMotion.current)
    return pointerInput(slides) {
        var ours = false
        var told = false
        val speed = VelocityTracker()
        // The speed counts every point of the touch: where it came down, the points between frames and where it was lifted. A quick flick has only a few moves after the touch slop, and without
        // the first and the last of them it reads slower than it was and falls back to the distance, which for a flick is short (owner, 2026-12-21: a quick swipe on the home has to work at once).
        detectDragGestures(
            onDragStart = { down, _, _ ->
                val start = down.position
                // The strip ends before its width, so its first pixel outside is ours: without a strip that is the edge itself.
                ours = start.x >= gestures.getLeft(density, layoutDirection) && start.x < size.width - gestures.getRight(density, layoutDirection) &&
                    start.y >= gestures.getTop(density) && start.y < size.height - gestures.getBottom(density)
                told = false
                speed.resetTracking()
                speed.addPointerInputChange(down)
                if (ours) slides.beginDrag()
            },
            onDragEnd = { up ->
                if (ours) {
                    speed.addPointerInputChange(up)
                    speed.calculateVelocity().let { scope.launch { slides.release(currentSpec, it.x, it.y, followFinger = !reduced) } }
                }
            },
            onDragCancel = { if (ours) scope.launch { slides.release(currentSpec) } },
            shouldAwaitTouchSlop = { true },
            orientationLock = null,
            onDrag = { change, amount ->
                if (!ours) return@detectDragGestures
                speed.addPointerInputChange(change)
                change.consume()
                slides.drag(amount.x, amount.y, size.width.toFloat(), size.height.toFloat(), currentBringing)
                if (!told && slides.fingerBringsSomething) {
                    told = true
                    currentOnBringing()
                }
            },
        )
    }
}
