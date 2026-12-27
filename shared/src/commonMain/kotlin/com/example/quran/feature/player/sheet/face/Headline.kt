package com.example.quran.feature.player.sheet.face

import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.SpanProgress
import com.example.quran.core.language.words.PlayerControlsText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SharedPlacesText

// The line under the surah name: where the recitation is, in a range or a page or a juz with the round it is in. While the finger drags the seek bar it names the ayah under the finger. A recording played whole
// says so in plain words (its clock stands with the time controls).
internal fun headline(state: PlayerState.Playing, scrubbed: Int?): String = when {
    scrubbed != null -> SharedPagesText.ayahOf(scrubbed, state.ayahCount)
    !state.following -> WHOLE_SURAH
    state.span != null -> spanHeadline(state, state.span)
    !state.isRange -> SharedPagesText.ayahOf(state.ayah.ayah, state.ayahCount)
    state.rounds == 1 -> PlayerControlsText.inRange(state.ayah.ayah, state.range.first, state.range.last)
    else -> PlayerControlsText.inRangeRound(state.ayah.ayah, state.range.first, state.range.last, state.round, state.rounds)
}

/** What a recording that is played whole is called, in the line under the name and on the pinned line: the same words as the player bar, because the listener cares that the surah plays whole. */
val WHOLE_SURAH: String get() = PlayerControlsText.wholeSurah

// "Ayah 5 · Page 12", with the part when the span crosses surahs and the round when it is played more than once.
private fun spanHeadline(state: PlayerState.Playing, progress: SpanProgress): String = buildString {
    append(SharedPlacesText.ayah(state.ayah.ayah) + " · " + progress.span.title)
    if (progress.span.parts.size > 1) append(PlayerControlsText.part(progress.part + 1, progress.span.parts.size))
    if (progress.rounds > 1) append(" " + PlayerControlsText.round(progress.round, progress.rounds))
}
