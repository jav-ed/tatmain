package com.example.quran.core.audio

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

/** What the player shows: nothing, an ayah being heard, or why nothing can be heard. */
sealed interface PlayerState {
    data object Idle : PlayerState

    /** A deliberate request is waiting for verified source metadata; Stop cancels it before anything can play. [retry] is set while a server that did not answer is asked again. */
    data class Preparing(val reciter: Reciter, val ayah: AyahRef, val retry: Retry? = null) : PlayerState

    /**
     * [ayah] is the one that is playing or, while [isPlaying] is false, the one that is paused. The queue is the
     * whole surah, so [hasPrevious] and [hasNext] follow from the ayah number. [leadIn] is the number of files that
     * come before the first ayah in the queue (the Bismillah of 1:1, see [PlaybackController]), so that the position
     * in the queue and the ayah can be told apart.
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
        val leadIn: Int = 0,
        val times: AyahTimes? = null,
        val following: Boolean = true,
        val range: IntRange = 1..ayahCount,
        val round: Int = 1,
        val rounds: Int = 1,
        val sample: Boolean = false,
        val span: SpanProgress? = null,
        /** Timed files become one queue item per ayah only while repeating each ayah; otherwise they remain continuous. */
        val sliced: Boolean = false,
        /** A requested selection has explicit timing bounds even when its range covers the whole surah. */
        val bounded: Boolean = false,
        val surahName: String = "",
        /** The native engine is waiting for bytes; this does not change the listener's play/pause choice. */
        val isBuffering: Boolean = false,
        /** Why a surah that should follow along plays whole, in our own words with the reason after them (times that could not be read), shown in the player sheet; null otherwise. */
        val note: String? = null,
    ) : PlayerState {
        val hasPrevious: Boolean get() = following && (ayah.ayah > range.first || span?.isFirstPart == false)
        val hasNext: Boolean get() = following && (ayah.ayah < range.last || span?.isLastPart == false)

        /** How far through what plays the player is, from 0 to 1: through the surah, or through the whole page or juz. */
        val progress: Float
            get() {
                val inSpan = span ?: return ayah.ayah.toFloat() / ayahCount
                val before = inSpan.span.parts.take(inSpan.part).sumOf { it.ayahs.count() }
                return (before + ayah.ayah - range.first + 1).toFloat() / inSpan.span.ayahCount
            }

        /** True while a run of ayat smaller than the surah is played. */
        val isRange: Boolean get() = range != 1..ayahCount

        // The files of one round in the queue: the lead-in, if the range starts at the first ayah and the surah has one, and then the ayat.
        private val roundSize: Int get() = leadIn + range.last - range.first + 1

        /** Where [ayah] sits in the queue, in the round that plays now. The first ayah of the range sits at the lead-in, if there is one. */
        fun queueIndexOf(ayah: Int): Int = (round - 1) * roundSize + if (ayah == range.first) 0 else leadIn + ayah - range.first

        /** This state for the file the engine says plays at [index] of the queue: its ayah and its round. The first two files of a surah with a lead-in both belong to the first ayah. */
        fun atQueueIndex(index: Int): Playing =
            copy(ayah = AyahRef(ayah.surah, maxOf(range.first, index % roundSize - leadIn + range.first)), round = index / roundSize + 1)

        /** True when the queue holds one file per ayah, so the engine's position in the queue tells the ayah. */
        val queuedPerAyah: Boolean get() = following && (times == null || sliced)
    }

    /** Playback could not start or stopped at [ayah]. [message] is in our own words and is shown as it is. */
    data class Problem(val reciter: Reciter, val ayah: AyahRef, val message: String, val retryable: Boolean = false) : PlayerState
}
