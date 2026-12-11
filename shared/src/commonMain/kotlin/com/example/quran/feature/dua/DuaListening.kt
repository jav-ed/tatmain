package com.example.quran.feature.dua

import com.example.quran.core.model.SavedPassage

/** What is heard of the dua now, by the number of the passage (from 0). Plain values: the page never imports the player, as the reader never does ([com.example.quran.feature.reader.ReaderAudio]). */
sealed interface DuaHearing {
    /** The passage that sounds or is being got ready, or null when none does. */
    val sounding: Int? get() = when (this) {
        is Starting -> passage
        is Hearing -> passage
        else -> null
    }

    data object Silent : DuaHearing

    /** The passage is being got ready. [retry] is the few words of a server that did not answer and is asked again ("Trying again · 2 of 3"), the same as the player bar says, or null. */
    data class Starting(val passage: Int, val retry: String? = null) : DuaHearing

    /** The passage is heard at [ayah], or waits while [isPlaying] is false. */
    data class Hearing(val passage: Int, val ayah: Int, val isPlaying: Boolean) : DuaHearing

    /** The passage could not be heard. [message] is in our own words and is shown as it is. */
    data class Problem(val passage: Int, val message: String) : DuaHearing
}

/**
 * What the page of a dua knows about hearing it, handed in by the app (Project_Manag/Docs/Dua/Redesign/listening_To_A_Dua.md). The sound is made by a second player that leaves the recitation as it was, and
 * the page only shows what is heard and says what to do. A build with no second player hands in null and the page offers no Listen.
 */
class DuaListening(
    val hearing: DuaHearing,
    /** Whether the voice chosen in the settings can start the surah at an ayah. A passage of a surah it cannot start gets a sentence that says so instead of Listen. */
    val startsAtAyah: (surah: Int) -> Boolean,
    /** Plays the passage number [from] of the given passages, and with `andOn` the passages after it, one after the other. */
    val onListen: (passages: List<SavedPassage>, from: Int, andOn: Boolean) -> Unit,
    val onPause: () -> Unit,
    val onResume: () -> Unit,
    /** Ends what is heard, for a page that goes on to another dua. */
    val onStop: () -> Unit,
    /** Opens the reciters, to choose a voice that can start at an ayah. */
    val onChooseReciter: () -> Unit,
)
