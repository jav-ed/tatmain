package com.example.quran.core.audio.queue

import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.engine.AudioItem

/** A fully checked queue, or the exact reason no audio may start. Nothing is substituted on failure. */
internal sealed interface PlaybackQueue {
    data class Ready(val state: PlayerState.Playing, val items: List<AudioItem>, val startIndex: Int, val startMillis: Long) : PlaybackQueue
    data class Failed(val problem: PlayerState.Problem) : PlaybackQueue
}
