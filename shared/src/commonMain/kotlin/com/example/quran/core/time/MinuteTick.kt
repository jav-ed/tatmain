package com.example.quran.core.time

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay

/**
 * The moment it is now, in whole seconds, renewed at the start of every minute: the times are shown to the minute, so the page has nothing to say in between.
 * With a clock that stands still (a test, a tool) nothing changes and nothing is redrawn.
 */
@Composable
fun rememberNowSeconds(clock: ZonedClock): State<Long> = produceState(clock.nowUtcSeconds(), clock) {
    while (true) {
        val now = clock.nowUtcSeconds()
        value = now
        // Wait for the next full minute, and a moment more so the clock has surely passed it.
        delay((SECONDS_PER_MINUTE - now.mod(SECONDS_PER_MINUTE)) * MILLIS_PER_SECOND + SETTLE_MILLIS)
    }
}

private const val SECONDS_PER_MINUTE = 60L
private const val MILLIS_PER_SECOND = 1000L
private const val SETTLE_MILLIS = 200L
