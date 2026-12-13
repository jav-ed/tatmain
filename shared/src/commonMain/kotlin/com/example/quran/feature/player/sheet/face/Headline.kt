package com.example.quran.feature.player.sheet.face

import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.SpanProgress

// The line under the surah name: where the recitation is, in a range or a page or a juz with the round it is in. While the finger drags the seek bar it names the ayah under the finger. A recording played whole
// says so in plain words (its clock stands with the time controls).
internal fun headline(state: PlayerState.Playing, scrubbed: Int?): String = when {
    scrubbed != null -> "Ayah $scrubbed of ${state.ayahCount}"
    !state.following -> WHOLE_SURAH
    state.span != null -> spanHeadline(state, state.span)
    !state.isRange -> "Ayah ${state.ayah.ayah} of ${state.ayahCount}"
    state.rounds == 1 -> "Ayah ${state.ayah.ayah}, in the range ${state.range.first} to ${state.range.last}"
    else -> "Ayah ${state.ayah.ayah}, in the range ${state.range.first} to ${state.range.last} · round ${state.round} of ${state.rounds}"
}

/** What a recording that is played whole is called, in the line under the name and on the pinned line: the same words as the player bar, because the listener cares that the surah plays whole. */
const val WHOLE_SURAH = "Whole surah"

// "Ayah 5 · Page 12", with the part when the span crosses surahs and the round when it is played more than once.
private fun spanHeadline(state: PlayerState.Playing, progress: SpanProgress): String = buildString {
    append("Ayah ${state.ayah.ayah} · ${progress.span.title}")
    if (progress.span.parts.size > 1) append(", part ${progress.part + 1} of ${progress.span.parts.size}")
    if (progress.rounds > 1) append(" · round ${progress.round} of ${progress.rounds}")
}
