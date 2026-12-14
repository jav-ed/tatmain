package com.example.quran.core.design.motion.canvas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlinx.coroutines.delay

/** A finite clock for overlapping taps, independent of weather and the ambient animation. */
@Stable
internal class RipplePlayback {
    private val rings = WaterRipples()
    private val seconds = Animatable(0f)
    private var end by mutableFloatStateOf(0f)
    private var sequence by mutableIntStateOf(0)

    fun tap(x: Float, depth: Float, still: Boolean) {
        if (still) rings.clear()
        rings.add(x, depth, seconds.value, paused = still)
        end = seconds.value + RIPPLE_SECONDS
        sequence++
    }

    @Composable
    fun Play(paused: Boolean, reduced: Boolean) {
        LaunchedEffect(sequence, paused, reduced) {
            if (sequence == 0) return@LaunchedEffect
            if (reduced) {
                // A short, stationary mark acknowledges the tap without spreading.
                delay(420)
                rings.clear()
            } else if (!paused && end > seconds.value) {
                seconds.animateTo(end, tween(((end - seconds.value) * 1000).toInt(), easing = LinearEasing))
                rings.clear()
            }
        }
    }

    fun draw(scope: DrawScope, horizon: Float, color: Color, viewport: Size = scope.size) {
        if (horizon >= viewport.height) return
        scope.clipRect(0f, horizon, viewport.width, viewport.height) {
            rings.draw(this, horizon, seconds.value, color, viewport)
        }
    }
}
