package com.example.quran.core.audio

import com.example.quran.core.download.transfer.Retry
import com.example.quran.core.audio.spoken.Heard
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the second player does, by the number of the passage (its place in the list given to [SecondPlayer.listen]). */
sealed interface SecondState {
    data object Silent : SecondState

    /** The passage [item] is being got ready: a streamed recording must first have its times. [retry] is set while a server that did not answer is asked again. */
    data class Preparing(val item: Int, val retry: Retry? = null) : SecondState

    /** The passage [item] is heard at [ayah], or paused while [isPlaying] is false. */
    data class Hearing(val item: Int, val ayah: AyahRef, val isPlaying: Boolean, val isBuffering: Boolean) : SecondState

    /** The passage [item] could not be played. [message] is in our own words and is shown as it is. */
    data class Problem(val item: Int, val message: String) : SecondState
}

/**
 * A second player beside the recitation, for short things that are heard on a page of their own: the passages of a dua (Project_Manag/Docs/Dua/Redesign/listening_To_A_Dua.md). It plays on [own], a
 * controller over an engine of its own, so the recitation's controller, queue, mode, sleep timer and screens are never touched except by one pause and one resume. When a passage starts while the
 * recitation plays, the recitation is paused; when this player stops, for any reason, the recitation is taken up again, but only if this player paused it: a recitation the reader had paused stays
 * paused. There is one voice at a time: when the reader starts the recitation by hand while a passage is heard, the passage stops and the recitation is left alone.
 *
 * It belongs to the process like the controllers, and is called where the engines want to be called (the main thread on the phones), which is also where [scope] runs.
 */
class SecondPlayer(private val recitation: PlaybackController, private val own: PlaybackController, scope: CoroutineScope) {
    private val _state = MutableStateFlow<SecondState>(SecondState.Silent)
    val state: StateFlow<SecondState> = _state.asStateFlow()

    // What was asked for: the passages, the one that is heard (or was asked for last), the last one to play, the voice and the names of the surahs.
    private var passages: List<SavedPassage> = emptyList()
    private var item = 0
    private var lastItem = 0
    private var reciter: Reciter? = null
    private var surahs: SurahLookup? = null

    // True from the tap on Listen until this player is stopped, has played the last passage or fails.
    private var running = false

    // True once the passage has been seen playing: only then an idle controller means that the passage ended. Before that it only means that the start has not come yet (a streamed recording is prepared first).
    private var started = false

    // True while the recitation is paused by this player, and not by the reader.
    private var holdingRecitation = false

    init {
        scope.launch { own.state.collect(::onOwnState) }
        scope.launch { recitation.state.collect(::onRecitationState) }
    }

    /**
     * Plays the passage number [from] of [passages] in [reciter]'s voice, and with [andOn] the passages after it, one after the other. A passage heard now is replaced. The speed and the repeats are the
     * reader's own, as they are set for the recitation. A recording that cannot start at an ayah stops here, because the page offers no Listen for it ([Reciter.startsAtAyah]).
     */
    fun listen(reciter: Reciter, passages: List<SavedPassage>, from: Int, andOn: Boolean, surahs: SurahLookup) {
        require(from in passages.indices) { "Passage $from is outside the ${passages.size} passages given to listen to" }
        val last = if (andOn) passages.lastIndex else from
        for (number in from..last) {
            require(reciter.startsAtAyah(passages[number].surah)) { "${reciter.name} cannot start surah ${passages[number].surah} at an ayah, so ${passages[number]} cannot be played on its own" }
        }
        this.passages = passages
        this.reciter = reciter
        this.surahs = surahs
        item = from
        lastItem = last
        // Only the first passage of a run decides what the recitation was doing: a second tap finds it paused by this player and must not take that for the reader's pause.
        if (!running) holdRecitation()
        running = true
        own.setMode(recitation.mode.value.copy(heard = Heard())) // A dua is heard in Arabic, whatever is heard while listening to a surah.
        startItem()
    }

    /** Pauses the passage that is heard. The recitation stays paused until this player stops. */
    fun pause() = own.pause()

    /** Plays the passage that was paused. */
    fun resume() = own.resume()

    /** Stops whatever is heard (also a message that is shown) and takes the recitation up again if this player paused it. Harmless when nothing is heard. */
    fun stop() {
        if (!running && _state.value is SecondState.Silent) return
        running = false
        _state.value = SecondState.Silent
        own.stop()
        releaseRecitation()
    }

    private fun holdRecitation() {
        holdingRecitation = (recitation.state.value as? PlayerState.Playing)?.isPlaying == true
        if (holdingRecitation) recitation.pause()
    }

    private fun releaseRecitation() {
        if (!holdingRecitation) return
        holdingRecitation = false
        // The reader may have stopped the recitation or chosen another meanwhile: only a recitation that still waits where this player left it is taken up.
        val now = recitation.state.value
        if (now is PlayerState.Playing && !now.isPlaying) recitation.resume()
    }

    private fun startItem() {
        val passage = passages[item]
        val surah = checkNotNull(surahs) { "The second player was started without the names of the surahs" }.of(passage.surah)
        started = false
        own.playRange(checkNotNull(reciter) { "The second player was started without a voice" }, passage.surah, surah.name, passage.first.ayah, passage.last.ayah, surah.ayahCount)
        // The flow does not tell the same message twice, and a passage that was tried again has the same message as before: a problem is taken in here, at once.
        (own.state.value as? PlayerState.Problem)?.let(::onOwnState)
    }

    private fun onOwnState(heard: PlayerState) {
        if (!running) {
            // A message stays until the next tap or the end of the page; anything else is the player settling after a stop.
            if (_state.value !is SecondState.Problem) _state.value = SecondState.Silent
            return
        }
        when (heard) {
            PlayerState.Idle -> if (started) endOfItem()
            is PlayerState.Resting -> error("The second player has no memory, so no recitation can rest in it: ${heard.ayah}")
            is PlayerState.Preparing -> _state.value = SecondState.Preparing(item, heard.retry)
            is PlayerState.Playing -> {
                started = true
                _state.value = SecondState.Hearing(item, heard.ayah, heard.isPlaying, heard.isBuffering)
            }
            // The passage cannot be heard, so the recitation that was waiting for it comes back, and the page shows why.
            is PlayerState.Problem -> {
                running = false
                _state.value = SecondState.Problem(item, heard.message)
                releaseRecitation()
            }
        }
    }

    private fun endOfItem() {
        if (item < lastItem) {
            item++
            startItem()
            return
        }
        running = false
        _state.value = SecondState.Silent
        releaseRecitation()
    }

    private fun onRecitationState(heard: PlayerState) {
        if (!running) return
        if (heard is PlayerState.Playing && heard.isPlaying) {
            // The reader started the recitation by hand: it wins, and this player leaves it alone.
            holdingRecitation = false
            running = false
            _state.value = SecondState.Silent
            own.stop()
        }
    }
}
