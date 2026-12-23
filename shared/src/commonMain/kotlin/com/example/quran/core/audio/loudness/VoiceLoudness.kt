package com.example.quran.core.audio.loudness

import kotlin.concurrent.Volatile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Brings every voice to one loudness, so a translation is as loud as the recitation before it and a change of reciter does not send the hand to the volume. A voice gets one gain for everything it says: the
 * loud and quiet places of a recitation stay as they were recited.
 *
 * The voices of the catalogue are known from the start ([MEASURED_VOICES]). Any other is measured on the phone while it plays, and leveled from the next start of the player on, never in the middle of a recitation: [keep] stores what
 * was learned, [recall] brings it back. Called from the main thread and from the thread of the sound.
 */
class VoiceLoudness(private val keep: (Map<String, Double>) -> Unit) {
    private val learned = MutableStateFlow<Map<String, Double>>(emptyMap())
    @Volatile private var inUse = MEASURED_VOICES

    /** What was learned in earlier days. What this run has learned meanwhile is newer and stays. */
    fun recall(saved: Map<String, Double>) = learned.update { saved + it }

    /** A new queue starts: what was learned until now counts from here. */
    fun renew() {
        inUse = learned.value + MEASURED_VOICES
    }

    /** How many dB louder (or quieter, below zero) [voice] is played. A voice that is not known yet plays as it was recorded. */
    fun gainOf(voice: String): Double = inUse[voice]?.let { (TARGET - it).coerceIn(-MOST, MOST) } ?: 0.0

    fun isKnown(voice: String): Boolean = voice in MEASURED_VOICES || voice in learned.value

    fun learn(voice: String, loudness: Double) {
        learned.update { it + (voice to loudness) }
        keep(learned.value)
    }

    companion object {
        /**
         * The loudness of every voice, in LUFS: the level of YouTube and Spotify, and close to the middle of the 101 voices (-14.7). Ahmad Al Nufais, the default voice, is louder than most (-12.5). Raising the
         * translations up to him would press their peaks down by more than 3 dB for up to 12 % of the time, here it is 0 to 3 % (owner, 2026-12-23: he may be adapted too).
         */
        const val TARGET = -14.0

        /** No voice is changed by more than this, or the noise of an old recording would be raised with it. */
        const val MOST = 8.0

        /** So much of a voice is heard before its loudness counts as known. */
        const val LEARNING_SECONDS = 120
    }
}
