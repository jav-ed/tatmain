package com.example.quran.core.design.motion.canvas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import com.example.quran.core.design.motion.LocalSystemReducesMotion

/**
 * One ambient clock for all layers. Read the value during drawing to keep frame updates out
 * of composition. Pausing preserves phase. A hidden app must not jump ahead on its next frame.
 */
@Composable
fun rememberCanvasSeconds(running: Boolean = true): FloatState =
    rememberFrameSeconds(running && !LocalSystemReducesMotion.current, preservePhase = true)

@Composable
internal fun rememberFrameSeconds(running: Boolean, preservePhase: Boolean): FloatState {
    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(running, preservePhase) {
        if (!running) return@LaunchedEffect
        // Let Compose suspend perpetual drawing when its test clock advances to idle.
        val start = withInfiniteAnimationFrameNanos { it }
        var previous = start
        var elapsed = if (preservePhase) (seconds.floatValue.toDouble() * SECOND).toLong() else 0L
        while (true) {
            val now = withInfiniteAnimationFrameNanos { it }
            val step = now - previous
            if (step < SECOND / 30) continue
            elapsed += if (preservePhase) step.coerceAtMost(SECOND / 10) else step
            seconds.floatValue = elapsed / SECOND.toFloat()
            previous = now
        }
    }
    return seconds
}

private const val SECOND = 1_000_000_000L
