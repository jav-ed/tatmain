package com.example.quran.core.audio

import com.example.quran.core.audio.spoken.Heard
import com.example.quran.core.language.words.PlayerQueueText
import com.example.quran.core.language.words.SharedActionsText

/** What happens when the last ayah of the surah that plays has been played (feature A8). */
enum class AfterSurah(private val labelWords: () -> String) {
    /** The player closes. */
    Stop({ SharedActionsText.stop }),

    /** The next surah starts, in the same voice. After the last surah of the Quran the player closes. */
    Continue({ PlayerQueueText.goOn }),

    /** The same surah starts again from its first ayah. */
    Repeat({ PlayerQueueText.again });

    val label: String get() = labelWords()
}

/** How many times something is played before the next thing (feature A8): an ayah file or timed slice, or a chosen range. */
enum class RepeatTimes(val times: Int, private val labelWords: () -> String) {
    Once(1, { PlayerQueueText.once }),
    Twice(2, { "2×" }),
    ThreeTimes(3, { "3×" }),
    FiveTimes(5, { "5×" }),
    TenTimes(10, { "10×" });

    val label: String get() = labelWords()
}

/** How fast the recitation is played (feature A9). The pitch stays the same at every speed. */
enum class PlaybackSpeed(val factor: Float, private val labelWords: () -> String) {
    Slow(0.75f, { "0.75×" }),
    Normal(1f, { PlayerQueueText.normal }),
    Brisk(1.25f, { "1.25×" }),
    Fast(1.5f, { "1.5×" });

    val label: String get() = labelWords()
}

/** How the player behaves beyond what is playing now: the listener's choices, kept in the settings and handed to the [PlaybackController]. */
data class PlayMode(
    /** Going on is what a listener expects (owner, 2026-12-22). */
    val afterSurah: AfterSurah = AfterSurah.Continue,
    val repeatEach: RepeatTimes = RepeatTimes.Once,
    /** How many times a chosen range of ayat is played, from the next range the listener starts. */
    val repeatRange: RepeatTimes = RepeatTimes.Once,
    val speed: PlaybackSpeed = PlaybackSpeed.Normal,
    /** The recitation, a translation read aloud, or both in turns (feature A14). */
    val heard: Heard = Heard(),
)

/** A surah as the player needs it to go on to it: the name the lock screen shows and the number of its ayat. */
data class SurahSummary(val name: String, val ayahCount: Int)

/** Tells the player about any surah by number. The screens hand it over once the metadata is loaded, because the player is created before that. */
fun interface SurahLookup {
    fun of(number: Int): SurahSummary
}
