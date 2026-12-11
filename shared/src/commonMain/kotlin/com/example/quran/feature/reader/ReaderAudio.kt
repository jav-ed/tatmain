package com.example.quran.feature.reader

import com.example.quran.core.audio.LitWord
import com.example.quran.core.model.AyahRef

/**
 * What the reader knows about listening, handed in by the app so the reader never imports the player.
 * [held] is the ayah the player holds, playing or paused, of any surah, or null when it holds nothing. [following] is
 * false when the recitation cannot say which ayah it is at (a surah in one file without times): then only the surah
 * of [held] is known, and no ayah is marked.
 */
class ReaderAudio(
    val held: AyahRef?,
    val following: Boolean,
    val isPlaying: Boolean,
    /** Plays the surah of the given place from that ayah on, with the voice chosen in the settings. */
    val onPlayFrom: (AyahRef) -> Unit,
    /** Whether the voice chosen in the settings can start the given surah at an ayah. False for a recording in one file whose times are missing or do not fit: it plays whole from its start, so the reader says so before the tap. */
    val startsAtAyah: (surah: Int) -> Boolean,
    /** Opens the reciters, to choose a voice that can start at an ayah. */
    val onChooseReciter: () -> Unit,
    /** Plays the ayat from the first to the last of one surah (a single ayah is the same place twice), as many times as the listener chose, and then stops. */
    val onPlayRange: (first: AyahRef, last: AyahRef) -> Unit,
    /** Plays the page of the Madinah Mushaf that holds the ayah, from its first ayah to its last, which may cross into other surahs, and then stops. */
    val onPlayPage: (AyahRef) -> Unit,
    /** Plays the juz that holds the ayah, from its first ayah to its last, and then stops. */
    val onPlayJuz: (AyahRef) -> Unit,
    /** Moves the recitation that is held to this ayah of its surah, within the range it plays; nothing for a recitation that cannot say which ayah it is at. */
    val onGoToAyah: (ayah: Int) -> Unit,
    /** Pauses what plays, plays what is paused. */
    val onToggle: () -> Unit,
    /** Shows the reader at the ayah the player holds, in place of this one: for the reader that shows another surah than the one that plays. */
    val onShowHeld: () -> Unit,
    /** The word recited now, where the voice has word times; read only by the ayah that plays. */
    val word: () -> LitWord? = { null },
) {
    /** The ayah to mark and to follow, or null when the player holds nothing or cannot say. */
    val current: AyahRef? get() = held.takeIf { following }
}
