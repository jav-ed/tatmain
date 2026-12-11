package com.example.quran.core.design.backdrop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos

/**
 * The time, in seconds since the background began to move, that a moving background is drawn at. It is read only inside drawing code, so a new
 * value redraws the scene and never recomposes the screen. It counts from the first frame and not from the start of the phone: a number of seconds that large leaves a float too coarse
 * for a smooth movement (a phone that has been on for ten days steps by a thirtieth of a second).
 *
 * The motion budget (Q13): the value changes at most about 30 times a second (a slow breeze needs no more,
 * and it leaves the frame time to scrolling text), and it does not change at all when [animate] is false.
 * A window or an app that is not visible gets no frames, so the clock stops by itself then.
 */
@Composable
fun rememberSceneSeconds(animate: Boolean): FloatState {
    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        val began = withFrameNanos { it }
        var lastUpdate = began
        while (true) {
            val now = withFrameNanos { it }
            if (now - lastUpdate >= MIN_NANOS_BETWEEN_UPDATES) {
                lastUpdate = now
                seconds.floatValue = (now - began) / NANOS_PER_SECOND
            }
        }
    }
    return seconds
}

private const val NANOS_PER_SECOND = 1_000_000_000f
private const val MIN_NANOS_BETWEEN_UPDATES = 33_000_000L
