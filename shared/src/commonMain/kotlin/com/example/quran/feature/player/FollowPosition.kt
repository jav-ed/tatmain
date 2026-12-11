package com.example.quran.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.example.quran.core.audio.PlayerState
import kotlinx.coroutines.delay

private const val FOLLOW_INTERVAL_MILLIS = 200L

// A word lasts about half a second, so where words are lit the player is asked twelve times a second: a word then lights within a tenth of a second of being heard.
private const val WORD_INTERVAL_MILLIS = 80L

/**
 * Asks the player, five times a second (twelve while words are lit), which ayah a recitation in one file per surah has reached ([onTick] is
 * `PlaybackController.followPosition`). It runs only while the player shows such a recitation, so a recitation per ayah,
 * a paused app that is not on screen and an idle player cost nothing. It runs on the thread of the screens, which is
 * the one the platform players want to be called from.
 */
@Composable
fun FollowPosition(state: PlayerState, onTick: () -> Unit) {
    val following = state is PlayerState.Playing && state.times != null
    val words = state is PlayerState.Playing && state.times?.words != null && state.isPlaying
    LaunchedEffect(following, words) {
        while (following) {
            onTick()
            delay(if (words) WORD_INTERVAL_MILLIS else FOLLOW_INTERVAL_MILLIS)
        }
    }
}
