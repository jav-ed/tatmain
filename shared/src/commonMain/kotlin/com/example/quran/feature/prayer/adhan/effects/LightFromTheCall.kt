package com.example.quran.feature.prayer.adhan.effects

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.compose.runtime.withFrameMillis
import kotlin.math.max

/**
 * Light from the call: soft rings that go out from the phrase in the middle of the screen and fade as they widen, as a voice carries over a town (the first pictures, 2026-12-03, option C). Until
 * the voice has checked phrase times a ring leaves every [RING_SECONDS], at an even pace that says nothing about the words; with times, a ring will leave at each phrase. [center] is the middle of the
 * phrase in pixels, [color] the ink of the screen. It draws nothing while [moving] is false (the reader removed animations): it is light that moves, so still it would only be a mark.
 */
@Composable
internal fun LightFromTheCall(center: Offset?, color: Color, moving: Boolean, modifier: Modifier = Modifier) {
    if (!moving || center == null) return
    // One clock for the rings, at most about 30 updates a second (the motion budget Q13); a screen that is not seen gets no frames, so the clock waits with it.
    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (isActive) {
            withFrameMillis { seconds.floatValue = (it - start) / 1000f }
            delay(FRAME_MILLIS)
        }
    }
    Canvas(modifier.fillMaxSize()) {
        val now = seconds.floatValue
        val reach = max(size.width, size.height) * REACH_SHARE
        val start = START_RADIUS.toPx()
        // The rings alive now: the youngest left at the last whole period, the older ones before it.
        val youngest = (now / RING_SECONDS).toInt()
        for (k in 0 until RINGS_ALIVE) {
            val age = now - (youngest - k) * RING_SECONDS
            if (age < 0f || youngest - k < 0) continue
            val share = (age / (RING_SECONDS * RINGS_ALIVE)).coerceIn(0f, 1f)
            // Eased out: a ring leaves quickly and slows as it widens, and fades to nothing at its widest.
            val eased = 1f - (1f - share) * (1f - share)
            val radius = start + (reach - start) * eased
            val strength = (1f - share) * (1f - share)
            drawCircle(color.copy(alpha = GLOW_ALPHA * strength), radius, center, style = Stroke(GLOW_WIDTH.toPx()))
            drawCircle(color.copy(alpha = LINE_ALPHA * strength), radius, center, style = Stroke(LINE_WIDTH.toPx()))
        }
    }
}

// A ring leaves this often, and lives for RINGS_ALIVE periods: slow enough to read as breath, not as a signal.
private const val RING_SECONDS = 4.2f
private const val RINGS_ALIVE = 3
private const val FRAME_MILLIS = 33L

// The rings start just outside the phrase and widen to this share of the longer side of the screen.
private val START_RADIUS = 70.dp
private const val REACH_SHARE = 0.7f

// A wide faint band with a fine line in it, so a ring is a glow and not a drawn circle.
private val GLOW_WIDTH = 14.dp
private val LINE_WIDTH = 1.dp
private const val GLOW_ALPHA = 0.10f
private const val LINE_ALPHA = 0.32f
