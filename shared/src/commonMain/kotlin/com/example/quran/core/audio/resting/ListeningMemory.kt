package com.example.quran.core.audio.resting

import com.example.quran.core.audio.PlayerState
import kotlinx.coroutines.flow.StateFlow

/**
 * Writes down where the recitation is, so that it waits there after the app was closed by the phone or updated (owner, 2026-12-24). It belongs to the process like the player and not to a screen,
 * because a recitation goes on, and is paused from the lock screen, while no screen exists.
 */
class ListeningMemory(private val store: ListeningStore) {
    private var recalled = false

    /** Follows [state] for as long as the process lives. One small write for each ayah, as the reader's own place has while reading. */
    suspend fun follow(state: StateFlow<PlayerState>) {
        var before: PlayerState = PlayerState.Idle
        var written: ListeningPlace? = null
        state.collect { now ->
            // The short hearing of a voice is no recitation to come back to, and it leaves the place of the one before it alone.
            val place = (now as? PlayerState.Playing)?.takeUnless { it.sample }?.let(ListeningPlace::of)
            if (place != null && place != written) store.save(place)
            // Heard to its end, or closed by the listener. A start that was cancelled or failed (no internet) keeps the place, and so does the first Idle of a new process.
            val over = now is PlayerState.Idle && (before is PlayerState.Resting || (before as? PlayerState.Playing)?.sample == false)
            if (over) store.forget()
            written = if (over) null else place ?: written
            before = now
        }
    }

    /** The place of the last visit, once in a process: a screen that is made again must not bring back what was closed meanwhile. */
    suspend fun recall(): ListeningPlace? {
        if (recalled) return null
        recalled = true
        return store.load()
    }
}
