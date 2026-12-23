package com.example.quran.core.audio.queue

import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.QueueTurn
import com.example.quran.core.audio.engine.AudioItem
import com.example.quran.core.audio.spoken.SpokenLibrary
import com.example.quran.core.audio.spoken.TranslationVoice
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
        val absent = mutableListOf<Int>()
        val turns = mutableListOf<QueueTurn>()
        val round = mutableListOf<AudioItem>()
        state.turns.forEachIndexed { index, turn ->
            turns += turn
            round += recited.items[index]
            // The Bismillah before the first ayah belongs to that ayah, so its translation waits until the ayah itself has been heard.
            if (state.turns.getOrNull(index + 1)?.ayah == turn.ayah) return@forEachIndexed
            val read = itemOf(request, voice, turn.ayah, repeatable = false)
            if (read == null) absent += turn.ayah else {
                turns += QueueTurn(turn.ayah, translation = true)
                round += read
            }
        }
        val inTurns = state.copy(turns = turns, note = absentNote(absent, "only recited"))
        return recited.copy(state = inTurns, items = List(request.rounds) { round }.flatten(), startIndex = inTurns.queueIndexOf(request.ayah))
    }

    fun alone(request: PlaybackRequest, voice: TranslationVoice, state: PlayerState.Playing): PlaybackQueue {
        val read = request.range.associateWith { itemOf(request, voice, it, repeatable = !request.sample) }
        val round = read.values.filterNotNull()
        if (round.isEmpty()) return PlaybackQueue.Failed(PlayerState.Problem(request.reciter, state.ayah, "${voice.reader} has not read the translation of these ayat"))
        val turns = read.filterValues { it != null }.keys.map { QueueTurn(it, translation = true) }
        val start = state.copy(turns = turns, note = absentNote((read.keys - turns.map { it.ayah }.toSet()).toList(), "left out")).let { it.atQueueIndex(it.queueIndexOf(request.ayah)) }
        val index = start.queueIndexOf(start.ayah.ayah)
        val items = List(request.rounds) { round }.flatten()
        return PlaybackQueue.Ready(start, items, index, items[index].startMillis)
    }

    // Repeating an ayah repeats what is learned by heart, the recitation; its translation follows once. Heard alone, the translation is what repeats.
    private fun itemOf(request: PlaybackRequest, voice: TranslationVoice, ayah: Int, repeatable: Boolean): AudioItem? {
        val places = checkNotNull(library) { "The translation of ${voice.id} was chosen where no translation can be played" }
        val place = places.placeOf(voice, AyahRef(request.surah, ayah)) ?: return null
        return AudioItem(place.source.url, "${request.surahName} · ayah $ayah", "${voice.reader} · ${voice.language}", voice.id, clip = place.clip, repeatableAyah = repeatable, stream = place.source)
    }

    private fun absentNote(ayat: List<Int>, instead: String): String? = when {
        ayat.isEmpty() -> null
        ayat.size == 1 -> "This reading does not have ayah ${ayat.single()}, so it is $instead."
        ayat.last() - ayat.first() == ayat.size - 1 -> "This reading does not have ayat ${ayat.first()} to ${ayat.last()}, so they are $instead."
        else -> "This reading does not have ayat ${ayat.joinToString()}, so they are $instead."
    }
}
