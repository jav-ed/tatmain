package com.example.quran.core.audio.queue

import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.QueueTurn
import com.example.quran.core.audio.engine.AudioItem
import com.example.quran.core.audio.spoken.SpokenLibrary
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.audio.spoken.notHereNote
import com.example.quran.core.audio.spoken.notReadNote
import com.example.quran.core.model.AyahRef

/** Why no translation is read although it was chosen: it is read after each ayah, and this recording does not say where an ayah ends. Nothing is cut on a guess. */
internal const val NO_TURNS = "This recording does not say where each ayah ends, so no translation can be read in between. Another reciter or the translation alone will work."

/**
 * Puts the reading of a translation into a queue (feature A14): after each ayah of the recitation, or alone. The recitation is whole and first in every turn, and no recording is changed: a turn is an item of the
 * queue like any other. An ayah the reading does not have is only recited, or passed over where the translation is heard alone, and the player says which.
 */
internal class TranslationTurns(private val library: SpokenLibrary?) {
    fun between(recited: PlaybackQueue.Ready, request: PlaybackRequest, voice: TranslationVoice): PlaybackQueue.Ready {
        val state = recited.state
        if (!state.following) return recited.copy(state = state.copy(note = state.note ?: NO_TURNS))
        val unread = mutableListOf<Int>()
        val turns = mutableListOf<QueueTurn>()
        val round = mutableListOf<AudioItem>()
        state.turns.forEachIndexed { index, turn ->
            turns += turn
            round += recited.items[index]
            // The Bismillah before the first ayah belongs to that ayah, so its translation waits until the ayah itself has been heard.
            if (state.turns.getOrNull(index + 1)?.ayah == turn.ayah) return@forEachIndexed
            val read = itemOf(request, voice, turn.ayah, repeatable = false)
            if (read == null) unread += turn.ayah else {
                turns += QueueTurn(turn.ayah, translation = true)
                round += read
            }
        }
        val inTurns = state.copy(turns = turns, note = noteOn(unread, request, voice, alone = false))
        return recited.copy(state = inTurns, items = List(request.rounds) { round }.flatten(), startIndex = inTurns.queueIndexOf(request.ayah))
    }

    fun alone(request: PlaybackRequest, voice: TranslationVoice, state: PlayerState.Playing): PlaybackQueue {
        val read = request.range.associateWith { itemOf(request, voice, it, repeatable = !request.sample) }
        val round = read.values.filterNotNull()
        if (round.isEmpty()) return PlaybackQueue.Failed(PlayerState.Problem(request.reciter, state.ayah, emptyWords(request, voice)))
        val turns = read.filterValues { it != null }.keys.map { QueueTurn(it, translation = true) }
        val start = state.copy(turns = turns, note = noteOn((read.keys - turns.map { it.ayah }.toSet()).toList(), request, voice, alone = true)).let { it.atQueueIndex(it.queueIndexOf(request.ayah)) }
        val index = start.queueIndexOf(start.ayah.ayah)
        val items = List(request.rounds) { round }.flatten()
        return PlaybackQueue.Ready(start, items, index, items[index].startMillis)
    }

    // Repeating an ayah repeats what is learned by heart, the recitation; its translation follows once. Heard alone, the translation is what repeats.
    private fun itemOf(request: PlaybackRequest, voice: TranslationVoice, ayah: Int, repeatable: Boolean): AudioItem? {
        val place = places(voice).placeOf(voice, AyahRef(request.surah, ayah))?.takeIf { it.onPhone != null || places(voice).streams } ?: return null
        return AudioItem(place.onPhone ?: place.source.url, "${request.surahName} · ayah $ayah", "${voice.title} · ${voice.language}", voice.id, clip = place.clip, repeatableAyah = repeatable, stream = place.source.takeIf { place.onPhone == null })
    }

    private fun places(voice: TranslationVoice) = checkNotNull(library) { "The translation of ${voice.id} was chosen where no translation can be played" }

    // An ayah that is only not downloaded is told apart from one the reading lacks.
    private fun noteOn(unread: List<Int>, request: PlaybackRequest, voice: TranslationVoice, alone: Boolean): String? {
        val (toGet, absent) = unread.partition { places(voice).placeOf(voice, AyahRef(request.surah, it)) != null }
        return listOfNotNull(notHereNote(voice, toGet, alone), notReadNote(absent, alone)).joinToString(" ").ifEmpty { null }
    }

    private fun emptyWords(request: PlaybackRequest, voice: TranslationVoice): String =
        if (request.range.any { places(voice).placeOf(voice, AyahRef(request.surah, it)) != null }) "The ${voice.language} of ${request.surahName} is not on this phone yet. Download it to hear it."
        else "The ${voice.language} reading does not have these ayat"
}
