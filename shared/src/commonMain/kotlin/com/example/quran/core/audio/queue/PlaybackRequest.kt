package com.example.quran.core.audio.queue

import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.SpanPart
import com.example.quran.core.audio.SpanProgress
import com.example.quran.core.audio.spoken.Heard

/** One part to prepare. Rounds belong to this range; a span keeps its whole-span rounds separately in [span]. */
internal data class PlaybackRequest(
    val reciter: Reciter,
    val surah: Int,
    val surahName: String,
    val ayah: Int,
    val ayahCount: Int,
    val range: IntRange = 1..ayahCount,
    val round: Int = 1,
    val rounds: Int = 1,
    val bounded: Boolean = false,
    val sample: Boolean = false,
    val span: SpanProgress? = null,
    /** The controller sets what the listener chose ([com.example.quran.core.audio.PlayMode.heard]) on every request but a hearing of a voice. */
    val heard: Heard = Heard(),
) {
    init {
        require(surahName.isNotBlank()) { "Playback request for surah $surah has no name" }
        require(range.first >= 1 && range.last <= ayahCount && ayah in range) { "Playback request $surah:$ayah, range=$range, ayahCount=$ayahCount is inconsistent" }
        require(round in 1..rounds) { "Playback request $surah:$ayah has round $round of $rounds" }
    }

    /** The request for one [part] of the page or the juz this one belongs to, only to look whether everything it needs is there. */
    fun ofPart(part: SpanPart) = PlaybackRequest(reciter, part.surah, part.surahName, part.ayahs.first, part.surahAyahCount, part.ayahs, bounded = true, heard = heard)

    companion object {
        fun of(state: PlayerState.Playing) = PlaybackRequest(
            state.reciter, state.ayah.surah, state.surahName, state.ayah.ayah, state.ayahCount,
            state.range, state.round, state.rounds, state.bounded || state.isRange, state.sample, state.span, state.heard,
        )
    }
}
