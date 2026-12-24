package com.example.quran.core.audio

import com.example.quran.core.audio.spoken.Heard
import com.example.quran.core.audio.spoken.notFoundNote
import com.example.quran.core.audio.timing.AyahTimes
import com.example.quran.core.download.transfer.Retry
import com.example.quran.core.model.AyahRef

/**
 * Where a page or a juz (feature A8) is while it plays: [part] is the index of the [PlaySpan.parts] that plays now, and [round] the one it is in
 * of [rounds] (how often the whole span is played, the mode's choice for a range when it was started).
 */
data class SpanProgress(val span: PlaySpan, val part: Int, val round: Int, val rounds: Int) {
    val isFirstPart: Boolean get() = part == 0
    val isLastPart: Boolean get() = part == span.parts.lastIndex
}

/** One item of the queue: the ayah it belongs to, and whether it is the reading of its translation and not the recitation. */
data class QueueTurn(val ayah: Int, val translation: Boolean = false)

/** What the player shows: nothing, an ayah being heard, or why nothing can be heard. */
sealed interface PlayerState {
    data object Idle : PlayerState

    /** A deliberate request is waiting for verified source metadata; Stop cancels it before anything can play. [retry] is set while a server that did not answer is asked again. */
    data class Preparing(val reciter: Reciter, val ayah: AyahRef, val retry: Retry? = null) : PlayerState

    /**
     * [ayah] is the one that is playing or, while [isPlaying] is false, the one that is paused. The queue is the
     * whole surah, so [hasPrevious] and [hasNext] follow from the ayah number. [turns] are the items of one round of the
     * queue, each with its ayah, so the position in the queue tells the ayah: an ayah may have several (the Bismillah of 1:1
     * before the first ayah, see [PlaybackController], or the translation read after it). Empty for a recording that is
     * played on without cuts.
     *
     * A recitation in one file per surah has [times] and the ayah is read off the playing position. A surah of such a
     * recitation without times plays from the start of its file and has [following] false: no ayah is marked, [ayah]
     * only names the surah, and there is nothing to skip to.
     *
     * A chosen run of ayat (feature A8) has a [range] smaller than the surah: the queue holds only its files, [rounds] times
     * one after the other, and [round] is the one that plays now. The surah plays whole when [range] is all of it.
     *
     * A page or a juz ([span]) plays one surah at a time: [range] and [ayahCount] are those of the part that plays now, and the controller starts the next
     * part when it has ended.
     *
     * A [sample] is a short hearing of a reciter (feature A5): the surah plays once and the player closes after it, whatever the mode says about
     * what comes after a surah.
     */
    data class Playing(
        val reciter: Reciter,
        val ayah: AyahRef,
        val ayahCount: Int,
        val isPlaying: Boolean,
        val turns: List<QueueTurn> = emptyList(),
        val times: AyahTimes? = null,
        val following: Boolean = true,
        val range: IntRange = 1..ayahCount,
        val round: Int = 1,
        val rounds: Int = 1,
        val sample: Boolean = false,
        val span: SpanProgress? = null,
        /** Timed files become one queue item per ayah only while repeating each ayah or taking turns with a translation; otherwise they remain continuous. */
        val sliced: Boolean = false,
        /** A requested selection has explicit timing bounds even when its range covers the whole surah. */
        val bounded: Boolean = false,
        val surahName: String = "",
        /** The native engine is waiting for bytes; this does not change the listener's play/pause choice. */
        val isBuffering: Boolean = false,
        /** Why a surah that should follow along plays whole, in our own words with the reason after them (times that could not be read), shown in the player sheet; null otherwise. */
        val note: String? = null,
        /** What the listener hears: the recitation, a translation read aloud, or both in turns (feature A14). */
        val heard: Heard = Heard(),
        /** True while the translation of [ayah] sounds, not its recitation. */
        val translating: Boolean = false,
        /** The ayat whose translation was not at its source when it was to be fetched. They were found out while listening, so they are not in [note]. */
        val notFound: List<Int> = emptyList(),
    ) : PlayerState {
        /** All that is to be said about what is heard, or null. */
        val said: String? get() = listOfNotNull(note, notFoundNote(notFound, alone = !heard.recitation)).joinToString(" ").ifEmpty { null }

        val hasPrevious: Boolean get() = following && (ayah.ayah > range.first || span?.isFirstPart == false)
        val hasNext: Boolean get() = following && (ayah.ayah < range.last || span?.isLastPart == false)

        /** How far through what plays the player is, from 0 to 1: through the surah, or through the whole page or juz. */
        val progress: Float
            get() {
                val inSpan = span ?: return ayah.ayah.toFloat() / ayahCount
                val before = inSpan.span.parts.take(inSpan.part).sumOf { it.ayahs.count() }
                return (before + ayah.ayah - range.first + 1).toFloat() / inSpan.span.ayahCount
            }

        /** Who is named as the voice: the reciter, or the reader of the translation where only that is heard. */
        val voiceName: String get() = heard.aloneVoice?.title ?: reciter.name

        /** True while a run of ayat smaller than the surah is played. */
        val isRange: Boolean get() = range != 1..ayahCount

        /**
         * Where [ayah] begins in the queue, in the round that plays now: at its first item, so the first ayah begins with the lead-in, if there is one. An ayah the reading of a translation does not
         * have is passed over to the next one that is there, or at the end to the last.
         */
        fun queueIndexOf(ayah: Int): Int = (round - 1) * turns.size + (turns.indexOfFirst { it.ayah >= ayah }.takeIf { it >= 0 } ?: turns.lastIndex)

        /** This state for the file the engine says plays at [index] of the queue: its ayah and its round. */
        fun atQueueIndex(index: Int): Playing {
            val turn = turns[index % turns.size]
            return copy(ayah = AyahRef(ayah.surah, turn.ayah), round = index / turns.size + 1, translating = turn.translation)
        }

        /** True when the queue holds items of one ayah each, so the engine's position in the queue tells the ayah. */
        val queuedPerAyah: Boolean get() = turns.isNotEmpty()
    }

    /**
     * The recitation of an earlier visit, waiting at [ayah]. Nothing of it is loaded and nothing is fetched until the listener taps Play, so the start of the app stays as light as before and needs
     * no internet. [range] and [span] are set when a run of ayat, a page or a juz was played, as in [Playing].
     */
    data class Resting(
        val reciter: Reciter,
        val ayah: AyahRef,
        val ayahCount: Int,
        val surahName: String,
        val range: IntRange? = null,
        val span: PlaySpan? = null,
        val heard: Heard = Heard(),
    ) : PlayerState {
        val voiceName: String get() = heard.aloneVoice?.title ?: reciter.name

        /** How far the ayah is through what was played, from 0 to 1, the same as [Playing.progress]. */
        val progress: Float
            get() {
                val whole = span ?: return ayah.ayah.toFloat() / ayahCount
                val before = whole.parts.takeWhile { it.surah != ayah.surah }.sumOf { it.ayahs.count() }
                return (before + ayah.ayah - checkNotNull(range) { "A resting ${whole.title} has no range" }.first + 1).toFloat() / whole.ayahCount
            }

        /** This place [ayahs] further on (or back), inside what was played of its surah. */
        fun movedBy(ayahs: Int): Resting = copy(ayah = AyahRef(ayah.surah, (ayah.ayah + ayahs).coerceIn(range ?: 1..ayahCount)))
    }

    /** Playback could not start or stopped at [ayah]. [message] is in our own words and is shown as it is. */
    data class Problem(val reciter: Reciter, val ayah: AyahRef, val message: String, val retryable: Boolean = false) : PlayerState
}
