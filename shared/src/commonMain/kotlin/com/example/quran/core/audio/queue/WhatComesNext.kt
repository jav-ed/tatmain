package com.example.quran.core.audio.queue

import com.example.quran.core.audio.AfterSurah
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.SpanProgress
import com.example.quran.core.audio.SurahLookup
import com.example.quran.core.model.SURAH_COUNT

/** The part of a page or a juz that [progress] stands at, from the ayah [startAt] of it: a checked range of its own, with the progress through the whole kept beside it. */
internal fun partRequest(reciter: Reciter, progress: SpanProgress, startAt: Int = progress.span.parts[progress.part].ayahs.first): PlaybackRequest {
    val part = progress.span.parts[progress.part]
    return PlaybackRequest(reciter, part.surah, part.surahName, startAt, part.surahAyahCount, part.ayahs, bounded = true, span = progress)
}

/** Where a page or a juz goes on when a part has ended: the next part, after the last one the first again while rounds are left, and then null. */
internal fun SpanProgress.next(): SpanProgress? = when {
    !isLastPart -> copy(part = part + 1)
    round < rounds -> copy(part = 0, round = round + 1)
    else -> null
}

/** What happens after a surah belongs to a surah played whole: a range that has played its rounds is over, and so is a sample. Null ends the recitation. */
internal fun requestAfter(playing: PlayerState.Playing, afterSurah: AfterSurah, surahs: SurahLookup?): PlaybackRequest? {
    if (surahs == null || playing.span != null || playing.isRange || playing.sample) return null
    val surah = playing.ayah.surah
    val target = when (afterSurah) {
        AfterSurah.Stop -> return null
        AfterSurah.Repeat -> surah
        AfterSurah.Continue -> if (surah < SURAH_COUNT) surah + 1 else return null
    }
    val summary = surahs.of(target)
    return PlaybackRequest(playing.reciter, target, summary.name, 1, summary.ayahCount)
}

/** The start of a recitation that rests, at its ayah. A repeated run begins its [rounds] anew. */
internal fun PlayerState.Resting.request(rounds: Int): PlaybackRequest = when {
    span != null -> partRequest(reciter, SpanProgress(span, span.parts.indexOfFirst { it.surah == ayah.surah }, round = 1, rounds = rounds), ayah.ayah)
    range != null -> PlaybackRequest(reciter, ayah.surah, surahName, ayah.ayah, ayahCount, range, rounds = rounds, bounded = true)
    else -> PlaybackRequest(reciter, ayah.surah, surahName, ayah.ayah, ayahCount)
}
