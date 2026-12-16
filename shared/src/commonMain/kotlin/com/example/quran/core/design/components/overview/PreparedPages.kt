package com.example.quran.core.design.components.overview

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.SubcomposeLayoutState
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.coroutines.delay

/**
 * Prepare only frequently opened, local pages. A prepared slot runs composition effects, so pages
 * that request focus, start downloads or own a live sensor should wait for an explicit opening.
 * No placement, drawing or input until selected. Closing drops the visited page and its transient state.
 */
@Composable
internal fun <K : Any> PreparedPages(
    active: K?, candidates: List<K>, modifier: Modifier, content: @Composable (K) -> Unit,
) {
    val state = remember { SubcomposeLayoutState() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val latest by rememberUpdatedState(content)
    val visible by rememberUpdatedState(active)
    val slots = remember(candidates) {
        candidates.associateWith { key ->
            @Composable {
                // A measured page can expose text to accessibility even before its first placement.
                val exposure = if (visible == key) Modifier else Modifier.clearAndSetSemantics {}
                Box(exposure) { latest(key) }
            }
        }
    }
    val ready = remember(slots) { mutableMapOf<K, SubcomposeLayoutState.PrecomposedSlotHandle>() }
    DisposableEffect(ready) {
        onDispose { ready.values.forEach { it.dispose() } }
    }
    SubcomposeLayout(state, modifier.onSizeChanged { size = it }) { constraints ->
        val child = active?.let { key ->
            ready.remove(key)
            subcompose(key, slots[key] ?: { Box { latest(key) } }).single().measure(constraints)
        }
        layout(constraints.maxWidth, constraints.maxHeight) { child?.place(0, 0) }
    }

    LaunchedEffect(active, slots, size) {
        if (active != null || slots.isEmpty() || size == IntSize.Zero) return@LaunchedEffect
        // Let startup and the return animation finish first. A quick swipe can always take the slot directly.
        delay(500)
        val bounds = Constraints.fixed(size.width, size.height)
        for ((key, render) in slots) {
            if (key !in ready) {
                val paused = state.createPausedPrecomposition(key, render)
                try {
                    while (!paused.isComplete) {
                        withFrameNanos { }
                        val start = TimeSource.Monotonic.markNow()
                        paused.resume { start.elapsedNow() >= 2.milliseconds }
                    }
                    ready[key] = paused.apply()
                } finally {
                    if (key !in ready && !paused.isComplete) paused.cancel()
                }
            }
            withFrameNanos { }
            ready[key]?.premeasure(0, bounds)
        }
    }
}
