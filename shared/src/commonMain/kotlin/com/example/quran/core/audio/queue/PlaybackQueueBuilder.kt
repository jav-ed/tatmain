package com.example.quran.core.audio.queue

import com.example.quran.core.audio.AudioShape
import com.example.quran.core.audio.PlayMode
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.QueueTurn
import com.example.quran.core.audio.engine.AudioClip
import com.example.quran.core.audio.engine.AudioItem
import com.example.quran.core.audio.engine.AudioLibrary
import com.example.quran.core.audio.spoken.SpokenLibrary
import com.example.quran.core.audio.timing.BadTimesFile
import com.example.quran.core.language.words.PlayerQueueText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.AyahRef

// The installed-file check and queue must agree on every file, including the lead-in.
internal fun ayahQueueFiles(surah: Int, range: IntRange): List<AyahRef> = buildList {
    if (range.first == 1 && surah != 1 && surah != 9) add(AyahRef(1, 1))
    for (ayah in range) add(AyahRef(surah, ayah))
}

/** File/timing preflight and queue composition, shared by ordinary playback, selections, spans and reciter changes. */
internal class PlaybackQueueBuilder(private val library: AudioLibrary, spoken: SpokenLibrary?) {
    private val translations = TranslationTurns(spoken)

    fun build(request: PlaybackRequest, mode: PlayMode): PlaybackQueue {
        val voice = request.heard.translation
        if (voice != null && !request.heard.recitation) return translations.alone(request, voice, stateOf(request))
        val recited = when (request.reciter.shape) {
            AudioShape.PerAyah -> ayahFiles(request)
            is AudioShape.PerSurah -> surahFile(request, mode)
        }
        return if (voice != null && recited is PlaybackQueue.Ready) translations.between(recited, request, voice) else recited
    }

    // The queue is one round of the files of the range, repeated. The lead-in belongs to ayah 1 in every round.
    private fun ayahFiles(request: PlaybackRequest): PlaybackQueue {
        val refs = ayahQueueFiles(request.surah, request.range)
        val leadIn = refs.size - request.range.count()
        val items = refs.mapIndexed { index, ref ->
            val file = library.fileOf(request.reciter, ref)
            val stream = if (file == null) library.streamOf(request.reciter, ref) else null
            val address = file ?: stream?.url ?: return missing(request, ref)
            AudioItem(address, "${request.surahName} · ${if (index < leadIn) PlayerQueueText.bismillah else SharedPlacesText.ayahInSentence(ref.ayah)}", request.reciter.name, request.reciter.id, repeatableAyah = !request.sample, stream = stream)
        }
        val state = stateOf(request).copy(turns = refs.mapIndexed { index, ref -> QueueTurn(if (index < leadIn) request.range.first else ref.ayah) })
        return PlaybackQueue.Ready(state, List(request.rounds) { items }.flatten(), state.queueIndexOf(request.ayah), 0L)
    }

    private fun surahFile(request: PlaybackRequest, mode: PlayMode): PlaybackQueue {
        val file = library.surahFileOf(request.reciter, request.surah)
        val stream = if (file == null) library.surahStreamOf(request.reciter, request.surah) else null
        val address = file ?: stream?.url ?: return missing(request, AyahRef(request.surah, request.ayah))
        val item = AudioItem(address, request.surahName, request.reciter.name, request.reciter.id, repeatableAyah = false, stream = stream)
        if (!request.reciter.startsAtAyah(request.surah)) {
            if (request.bounded) return failed(request,
                PlayerQueueText.noTimings(request.reciter.name, request.surahName))
            // A surah without accepted times plays whole from its start, installed or streamed alike: the cause is the published table (missing, another count of rows, made for another take), not the download,
            // and nothing is ever marked or cut on a guess. Why, and how many surahs: Project_Manag/Docs/Assets/Reciters/known_Issues.md ("A surah that plays whole"). The failure above is worded for every cause.
            return PlaybackQueue.Ready(stateOf(request).copy(ayah = AyahRef(request.surah, 1), following = false), listOf(item), 0, 0L)
        }
        val times = try {
            library.timesOf(request.reciter, request.surah, request.ayahCount)
        } catch (bad: BadTimesFile) {
            val reason = PlayerQueueText.timesUnread(request.reciter.name, request.surahName)
            if (request.bounded) return failed(request, PlayerQueueText.noSelection(reason, bad.message ?: bad.toString()))
            // The owner's choice (2026-12-03): say what went wrong and still let the surah be heard, whole from its start, with no ayah marked on a guess.
            return PlaybackQueue.Ready(stateOf(request).copy(ayah = AyahRef(request.surah, 1), following = false, note = PlayerQueueText.playsWhole(reason, bad.message ?: bad.toString())), listOf(item), 0, 0L)
        } ?: return failed(request, PlayerQueueText.timesNotHere(request.reciter.name, request.surahName))
        val sliced = !request.sample && slices(mode)
        val state = stateOf(request).copy(times = times, sliced = sliced, turns = if (sliced) request.range.map(::QueueTurn) else emptyList())
        val round = if (sliced) request.range.map { ayah ->
            item.copy(title = SharedPlacesText.surahAyah(request.surahName, ayah), clip = AudioClip(times.startOf(ayah), times.endOf(ayah)), repeatableAyah = true)
        } else listOf(item.copy(ayahStarts = times.startsMillis, clip = if (request.bounded) AudioClip(times.startOf(request.range.first), times.endOf(request.range.last)) else null))
        val items = List(request.rounds) { round }.flatten()
        val index = if (sliced) state.queueIndexOf(request.ayah) else request.round - 1
        val position = times.startOf(request.ayah)
        items[index].requirePosition(position)
        return PlaybackQueue.Ready(state, items, index, position)
    }

    private fun stateOf(request: PlaybackRequest) = PlayerState.Playing(
        request.reciter, AyahRef(request.surah, request.ayah), request.ayahCount, isPlaying = true,
        range = request.range, round = request.round, rounds = request.rounds, sample = request.sample, span = request.span,
        bounded = request.bounded, surahName = request.surahName, heard = request.heard,
    )

    private fun missing(request: PlaybackRequest, ref: AyahRef) = failed(request, PlayerQueueText.audioNotHere(request.reciter.name, ref))

    private fun failed(request: PlaybackRequest, reason: String) = PlaybackQueue.Failed(PlayerState.Problem(request.reciter, AyahRef(request.surah, request.ayah), reason))

    companion object {
        /** Whether a recording of a whole surah is cut into its ayat: to repeat each one, or to let its translation follow. */
        fun slices(mode: PlayMode): Boolean = mode.repeatEach.times > 1 || mode.heard.inTurns
    }
}
