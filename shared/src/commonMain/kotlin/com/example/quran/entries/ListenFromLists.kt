package com.example.quran.entries

import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.design.components.rows.places.RowAudio
import com.example.quran.core.model.QuranMetadata
import com.example.quran.feature.surahlist.BrowseBy

// The play buttons of the All surahs page (feature A8, N3): what the player holds says which row plays, and a tap starts a row or pauses and resumes the one that plays.
// It lives with the entries because it joins two features, the list and the player, which do not know each other.

/**
 * What the player does with the entry [index] (counted from 0) of the list [browseBy]. A surah row is the surah that plays whole or from an ayah on, not a range or a
 * sample of it. Every other list is told by the title of the page, the juz or the run that plays, which is what a span is called.
 */
internal fun rowAudio(state: PlayerState, browseBy: BrowseBy, index: Int): RowAudio {
    val now = state as? PlayerState.Playing ?: return RowAudio.None
    val isThis = if (browseBy == BrowseBy.Surah) now.span == null && !now.isRange && !now.sample && now.ayah.surah == index + 1 else now.span?.span?.title == browseBy.title(index)
    return when {
        !isThis -> RowAudio.None
        now.isPlaying -> RowAudio.Playing
        else -> RowAudio.Paused
    }
}

/** The play button of a row: the row that plays now pauses or resumes, any other row starts in the voice [reciter]. A surah plays like the top button of the reader does, the other lists as a run of ayat. */
internal fun listenFromList(player: PlaybackController, state: PlayerState, reciter: Reciter, metadata: QuranMetadata, browseBy: BrowseBy, index: Int) {
    if (rowAudio(state, browseBy, index) != RowAudio.None) return player.toggle()
    if (browseBy == BrowseBy.Surah) metadata.surah(index + 1).let { player.playFrom(reciter, it.number, it.transliteratedName, 1, it.ayahCount) }
    else player.playSpan(reciter, browseBy.span(metadata, index))
}
