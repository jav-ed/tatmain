package com.example.quran.core.audio.engine

import com.example.quran.core.audio.timing.AyahTimes
import com.example.quran.core.audio.timing.BadTimesFile
import com.example.quran.core.audio.Reciter
import com.example.quran.core.model.AyahRef

/**
 * An engine that makes no sound and writes down what it was asked. The tests drive its listener by hand to say
 * what a real player would report, so the controller and the screens can be checked without a speaker.
 */
class FakeAudioEngine : AudioEngine {
    override var listener: AudioEngine.Listener? = null

    var items: List<AudioItem> = emptyList()
    val files: List<String> get() = items.map { it.file }
    var index = -1
    var paused = false
    var stopped = false

    /** Where in the file that plays now it is. A test moves it by hand to say what a real player would report. */
    var position = 0L

    var repeatTimes = 1
    var playbackSpeed = 1f
    var playerVolume = 1f

    override fun repeatEach(times: Int) {
        repeatTimes = times
    }

    override fun setSpeed(speed: Float) {
        playbackSpeed = speed
    }

    override fun setVolume(volume: Float) {
        playerVolume = volume
    }

    override fun play(items: List<AudioItem>, startIndex: Int, startMillis: Long, playWhenReady: Boolean) {
        this.items = items
        index = startIndex
        position = startMillis
        paused = !playWhenReady
        stopped = false
        listener?.onItem(startIndex)
        listener?.onPlayingChanged(playWhenReady)
    }

    override fun pause() {
        paused = true
        listener?.onPlayingChanged(false)
    }

    override fun resume() {
        paused = false
        listener?.onPlayingChanged(true)
    }

    override fun skipTo(index: Int, play: Boolean) {
        this.index = index
        position = items[index].startMillis
        paused = !play
        listener?.onItem(index)
        listener?.onPlayingChanged(play)
    }

    override fun seekTo(millis: Long) {
        position = millis
    }

    var duration: Long? = null
    override fun durationMillis(): Long? = duration

    override fun positionMillis(): Long = position

    override fun stop() {
        stopped = true
        items = emptyList()
        index = -1
    }

    /** What a real player reports when the list has played to its end. */
    fun finish() = listener?.onEnded()

    /** What a real player reports when a file cannot be decoded. */
    fun fail(index: Int, reason: String) = listener?.onFailure(index, reason)
}

/**
 * A library that has the files of the given surahs for every reciter, under made-up paths. The ayat of a surah per
 * file start every ten seconds. A surah of [withoutTimesFile] has its audio but no times, a surah in [badTimes] has a damaged times file.
 */
class FakeAudioLibrary(
    private val surahs: Set<Int>,
    private val withoutTimesFile: Set<Int> = emptySet(),
    private val badTimes: Set<Int> = emptySet(),
) : AudioLibrary {
    override fun fileOf(reciter: Reciter, ref: AyahRef): String? =
        if (ref.surah in surahs) "/audio/${reciter.folder}/${reciter.fileName(ref)}" else null

    override fun surahFileOf(reciter: Reciter, surah: Int): String? =
        if (surah in surahs) "/audio/${reciter.folder}/${reciter.surahFileName(surah)}" else null

    override fun timesOf(reciter: Reciter, surah: Int, ayahCount: Int): AyahTimes? = when (surah) {
        !in surahs, in withoutTimesFile -> null
        in badTimes -> throw BadTimesFile("The times of surah $surah are damaged")
        else -> AyahTimes(List(ayahCount) { it * 10_000L }, List(ayahCount) { it * 10_000L + 9_000L })
    }
}
