package com.example.quran.core.audio.engine

/**
 * The part of playback that differs per platform: it plays a list of audio files one after the other and says
 * what happens. Android uses ExoPlayer, the desktop tool decodes with JLayer, iOS uses AVQueuePlayer. Everything
 * else (which files, which ayah is shown, what a button does) lives once in [PlaybackController].
 *
 * Calls come from the controller on the platform player's thread (the main thread on phones). An engine may report
 * from its decoding thread, so a listener must be safe to call from there.
 */
interface AudioEngine {
    /** Set once by the controller that owns this engine. */
    var listener: Listener?

    /**
     * Replaces the list with [items] (absolute files or explicitly pinned provider sources, with lock-screen words) and starts playing at
     * [startIndex], [startMillis] into the unchanged source file. Every engine enforces each item's [AudioItem.clip],
     * including while the app is in the background. Positions always use source-file milliseconds, never clip-relative time.
     * [playWhenReady] also allows preparing a paused queue without briefly emitting sound. Playback runs to the end of the list.
     */
    fun play(items: List<AudioItem>, startIndex: Int, startMillis: Long = 0L, playWhenReady: Boolean = true)

    fun pause()

    fun resume()

    /**
     * Jumps to [index] of the list given to [play], and plays from there when [play] is true or waits there paused when it is false (a slider moved while paused
     * must not start the recitation, owner 2026-12-04). Playback goes on with the screen off and the app closed, where the platform allows.
     */
    fun skipTo(index: Int, play: Boolean)

    /** Jumps to [millis] of the file that plays now and keeps playing. The lock screen can do the same by itself, see [positionMillis]. */
    fun seekTo(millis: Long)

    /**
     * How far into the file that plays now it is. A recitation in one file per surah has no list to read the ayah from,
     * so the controller asks for this, a few times a second, and finds the ayah in [AyahTimes]. Called on the thread of the screens.
     */
    fun positionMillis(): Long

    /** Length of the current uncut recording. Null until the engine knows its length, never an estimate from the file size. */
    fun durationMillis(): Long?

    /**
     * How many times each file of the list plays before the next one starts, 1 for once. It applies to a list of one file per
     * ayah or a bounded ayah slice ([AudioItem.repeatableAyah]), never to a continuous whole-surah recording. Takes effect from
     * the file that plays now, and stays for the lists that follow.
     */
    fun repeatEach(times: Int)

    /** The speed of the sound, 1.0 is normal, with the pitch kept. Stays for the lists that follow. */
    fun setSpeed(speed: Float)

    /** The volume of the player itself, 0.0 to 1.0, which the sleep timer fades. The volume of the phone is not touched. Stays for the lists that follow. */
    fun setVolume(volume: Float)

    /** Stops and forgets the list. */
    fun stop()

    interface Listener {
        /** The file at [index] of the list is the one playing now. Reported when it starts and at every change. */
        fun onItem(index: Int)

        /** Whether playback is wanted, including while opening a file; false while paused. */
        fun onPlayingChanged(isPlaying: Boolean)

        /** Report native waiting separately from playWhenReady, which also stays true during buffering. */
        fun onBufferingChanged(isBuffering: Boolean) = Unit

        /** The last file of the list has been played to its end. */
        fun onEnded()

        /** The file at [index] could not be played. [reason] is the platform's own wording, for the developer. */
        fun onFailure(index: Int, reason: String)

        /**
         * The file at [index] is not at its source as the app knows it. This can be reported before the file is due, while an earlier one still plays. True lets the engine leave a moment of silence in its
         * place and play on; false makes it a failure once it is due.
         */
        fun onNotAtSource(index: Int): Boolean = false
    }
}
