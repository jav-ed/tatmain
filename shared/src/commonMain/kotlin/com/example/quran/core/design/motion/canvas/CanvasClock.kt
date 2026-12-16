package com.example.quran.core.design.motion.canvas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import kotlinx.coroutines.delay

/**
 * One ambient clock for all layers. Read the value during drawing to keep frame updates out
 * of composition. Pausing preserves phase. A hidden app must not jump ahead on its next frame.
 */
@Composable
fun rememberCanvasSeconds(running: Boolean = true): FloatState =
    rememberFrameSeconds(running && !LocalSystemReducesMotion.current, preservePhase = true)

@Composable
internal fun rememberFrameSeconds(running: Boolean, preservePhase: Boolean, settleWhenIdle: Boolean = false): FloatState {
    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(running, preservePhase, settleWhenIdle) {
        if (!running) return@LaunchedEffect
        // Let Compose suspend perpetual drawing when its test clock advances to idle.
        val start = withInfiniteAnimationFrameNanos { it }
        var previous = start
        var elapsed = if (preservePhase) (seconds.floatValue.toDouble() * SECOND).toLong() else 0L
        val cadence = CanvasCadence(settleWhenIdle)
        while (true) {
            val now = withInfiniteAnimationFrameNanos { it }
            val step = now - previous
            if (!cadence.due(step)) continue
            elapsed += if (preservePhase) step.coerceAtMost(SECOND / 10) else step
            seconds.floatValue = elapsed / SECOND.toFloat()
            previous = now
            // Sleep through redundant callbacks, then synchronize with the display again.
            if (cadence.settled) delay(40)
        }
    }
    return seconds
}

/** Only opt in slow ambient artwork. Gesture transforms and playback use their own clocks. */
internal class CanvasCadence(private val settleWhenIdle: Boolean) {
    private var runningNanos = 0L
    val settled: Boolean get() = settleWhenIdle && runningNanos >= 5 * SECOND

    fun due(step: Long): Boolean {
        // Allow sub-millisecond display jitter so 60, 90 and 120 Hz all land on a regular 15 Hz beat.
        val interval = if (settled) SECOND / 15 - 500_000L else SECOND / 30
        if (step < interval) return false
        // Resume at the original cadence after the surface has been hidden.
        runningNanos = if (step > SECOND / 2) 0L else runningNanos + step
        return true
    }
}

private const val SECOND = 1_000_000_000L
