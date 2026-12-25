package com.example.quran.offscreen.standins

import com.example.quran.core.audio.engine.AudioEngine
import com.example.quran.core.audio.engine.AudioItem
import com.example.quran.core.audio.engine.AudioLibrary
import com.example.quran.core.audio.spoken.SpokenLibrary
import com.example.quran.core.audio.spoken.SpokenPlace
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.audio.streaming.StreamSource
import com.example.quran.core.audio.timing.AyahTimes
import com.example.quran.core.audio.Reciter
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.Retry
import com.example.quran.core.model.AyahRef

/**
 * The player of an offscreen run: it makes no sound and reports at once what a real engine would report, so the
 * pictures show the real player bar and the follow-along of the real reader without any audio file.
 */
class SilentAudioEngine(private val buffering: Boolean = false) : AudioEngine {
    override var listener: AudioEngine.Listener? = null

    // The position stays where playing started, so a recitation per surah shows the ayah it was started at.
    private var position = 0L
    private var items: List<AudioItem> = emptyList()

    override fun play(items: List<AudioItem>, startIndex: Int, startMillis: Long, playWhenReady: Boolean) {
        this.items = items
        position = startMillis
        listener?.onItem(startIndex)
        listener?.onPlayingChanged(playWhenReady)
        listener?.onBufferingChanged(buffering)
    }

    override fun pause() {
        listener?.onPlayingChanged(false)
    }

    override fun resume() {
        listener?.onPlayingChanged(true)
    }

    override fun skipTo(index: Int, play: Boolean) {
        position = items[index].startMillis
        listener?.onItem(index)
        listener?.onPlayingChanged(play)
    }

    override fun seekTo(millis: Long) {
        position = millis
    }

    // A fixed length for the silent preview of the recording controls.
    override fun durationMillis(): Long = 760_000L

    override fun positionMillis(): Long = position

    override fun repeatEach(times: Int) = Unit

    override fun setSpeed(speed: Float) = Unit

    override fun setVolume(volume: Float) = Unit

    override fun stop() = Unit
}

/** A library that has every file ([present]) or none, under made-up paths, to see the player with or without audio. */
class SilentAudioLibrary(private val present: Boolean, private val mode: String = "on") : AudioLibrary {
    private var attempts = 0
    private var prepared = false

    override fun needsPreparation(reciter: Reciter, surah: Int, ayahCount: Int): Boolean = !prepared && mode in setOf("preparing", "again", "retry")

    override suspend fun prepare(reciter: Reciter, surah: Int, ayahCount: Int, onRetry: (Retry) -> Unit) {
        when (mode) {
            "preparing" -> kotlinx.coroutines.awaitCancellation()
            "again" -> { onRetry(Retry(2, 3)); kotlinx.coroutines.awaitCancellation() }
            "retry" -> if (attempts++ == 0) throw DownloadFailure.NoConnection()
            else -> error("No preparation scenario was selected: $mode")
        }
        prepared = true
    }

    override fun fileOf(reciter: Reciter, ref: AyahRef): String? = if (present) "/silent/${reciter.folder}/${reciter.fileName(ref)}" else null

    override fun surahFileOf(reciter: Reciter, surah: Int): String? = if (present) "/silent/${reciter.folder}/${reciter.surahFileName(surah)}" else null

    // Evenly spaced made-up times, so the follow-along can be looked at without a recording.
    override fun timesOf(reciter: Reciter, surah: Int, ayahCount: Int): AyahTimes? =
        if (present) AyahTimes(List(ayahCount) { it * 10_000L }, List(ayahCount) { it * 10_000L + 9_000L }) else null
}

/** Every ayah of every reading but 4:92, under addresses that are never asked, to see the choice of a language, what it changes, and what is said about an ayah that a reading lacks. */
class SilentSpokenLibrary : SpokenLibrary {
    override fun isReady(voice: TranslationVoice): Boolean = true
    override suspend fun prepare(voice: TranslationVoice) = Unit
    override fun placeOf(voice: TranslationVoice, ref: AyahRef) =
        if (ref == AyahRef(4, 92)) null else SpokenPlace(StreamSource("https://cdn.islamic.network/silent/${voice.id}/${ref.surah}-${ref.ayah}.mp3", null, 1), null, path = "Spoken/silent.mp3")
}
