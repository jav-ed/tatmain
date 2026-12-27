package com.example.quran.core.audio

import com.example.quran.core.audio.engine.AudioEngine
import com.example.quran.core.audio.engine.AudioLibrary
import com.example.quran.core.audio.queue.PlaybackQueue
import com.example.quran.core.audio.queue.PlaybackQueueBuilder
import com.example.quran.core.audio.queue.PlaybackPreparation
import com.example.quran.core.audio.queue.PlaybackRequest
import com.example.quran.core.audio.queue.NO_TURNS
import com.example.quran.core.audio.queue.next
import com.example.quran.core.audio.queue.partRequest
import com.example.quran.core.audio.queue.request
import com.example.quran.core.audio.queue.requestAfter
import com.example.quran.core.audio.resting.ListeningMemory
import com.example.quran.core.audio.sleep.SleepClock
import com.example.quran.core.audio.sleep.SleepTimer
import com.example.quran.core.audio.spoken.SpokenLibrary
import com.example.quran.core.audio.spoken.Heard
import com.example.quran.core.audio.timing.AyahTimes
import com.example.quran.core.language.words.PlayerQueueText
import com.example.quran.core.model.AyahRef
import kotlinx.coroutines.CoroutineScope
import kotlin.concurrent.Volatile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What a listener can do: play a surah from an ayah on, pause, skip and stop. It decides which files make the queue
 * (the whole surah, so Previous also works from the middle) and keeps [state], the one thing the screens show.
 * Sound comes from the platform's [AudioEngine].
 *
 * Two shapes of recitation exist ([AudioShape]). With one file per ayah the queue holds an item per ayah and the engine
 * says which one plays. With one file per surah the queue holds the one file, the start is a seek to the ayah's time and
 * the screens call [followPosition] a few times a second, which finds the ayah at the playing position. The recording is
 * continuous for ordinary whole-surah playback. Only an explicitly bounded selection or repeating each ayah uses the
 * source's start and end times; no source file is rewritten. The accuracy of those cuts is the accuracy of the supplied timings.
 *
 * The Bismillah: the text of ayah 1 of every surah but 1 and 9 begins with it, as Tanzil publishes it, but the recordings
 * of those ayat do not contain it (their lengths show it: ayah 1 of Al-Baqara is 7.8 seconds, the Bismillah alone 6.1). So a
 * surah that shows it in its first ayah plays the recording of 1:1 first, and sound and text agree. While that file plays,
 * the shown ayah is ayah 1.
 *
 * A run of ayat (feature A8, [playRange]) queues only its files, repeated as often as the mode says, and ends the player when it has played.
 * A page or a juz ([playSpan]) is a run that crosses surahs: it plays one part (one surah) at a time and starts the next part when a part has ended.
 *
 * What happens after the last ayah is the [PlayMode]: stop, go on to the next surah or play the same one again. Going on
 * needs the names and sizes of the surahs, which [surahLookup] gives once the screens have loaded them.
 *
 * A translation can be read aloud (feature A14): after each ayah or alone, as [PlayMode.heard] says, in one of the voices of [spoken]. It is never laid over the recitation: the queue holds both in turns.
 *
 * The sleep timer ([sleepTimer]) pauses the recitation after some minutes, with a fade over the last seconds, or stops it
 * at the end of the surah. It runs on [scope], which belongs to the process like the controller itself.
 *
 * The state lives only in the flow, never in fields beside it, because the engine reports from its own thread.
 * A local-only library reports a missing recording through [PlayerState.Problem]. A streaming library first prepares
 * verified timing metadata and then supplies explicitly pinned provider sources; it never substitutes another recording.
 * One controller must exist per engine, so the platform apps create it once.
 */
class PlaybackController(
    private val engine: AudioEngine,
    private val library: AudioLibrary,
    /** Runs the sleep timer. It must run where the engine may be called: the main thread for ExoPlayer and AVPlayer. */
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    /** The readings of the translations; null where the platform cannot play them, and then the choice is not offered. */
    private val spoken: SpokenLibrary? = null,
    /** Keeps the place of the recitation from one visit to the next; null for a player whose place is of no use later (a passage of a dua). */
    val memory: ListeningMemory? = null,
) {
    private val queues = PlaybackQueueBuilder(library, spoken)
    private val preparation = PlaybackPreparation(library, spoken, scope)
    private var lastRequest: PlaybackRequest? = null
    private var lastPlayWhenReady = true
    private val _state = MutableStateFlow<PlayerState>(PlayerState.Idle)
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    // The word that sounds now, apart from [state]: it changes several times a second, and only the ayah that plays reads it, so the rest of the screen is not drawn again for it.
    private val _word = MutableStateFlow<LitWord?>(null)
    val word: StateFlow<LitWord?> = _word.asStateFlow()

    private val _mode = MutableStateFlow(PlayMode())
    val mode: StateFlow<PlayMode> = _mode.asStateFlow()

    /** Whether a translation can be heard here at all. */
    val readsTranslations: Boolean get() = spoken != null

    /** Whether a translation is heard over the internet too, or only once it is on the phone. */
    val streamsTranslations: Boolean get() = spoken?.streams == true

    /** Set by the screens when the metadata is loaded. Without it a recitation that ends simply ends. */
    @Volatile var surahLookup: SurahLookup? = null

    fun setMode(mode: PlayMode) {
        followPosition()
        _mode.value = mode
        engine.repeatEach(mode.repeatEach.times)
        engine.setSpeed(mode.speed.factor)
        prepareWhatFollows()
        _state.update { if (it is PlayerState.Resting) it.copy(heard = mode.heard) else it }
        preparation.current?.let { pending ->
            if (pending.heard != mode.heard && !pending.sample) start(pending, lastPlayWhenReady)
            return
        }
        val current = _state.value as? PlayerState.Playing ?: return
        if (current.sample) return
        if (!current.following && current.heard.recitation && mode.heard.recitation) {
            // A recording without ayah marks plays on: there is no place between its ayat for a translation, and starting it again would only lose the listener's place.
            _state.update { if (it is PlayerState.Playing) it.copy(heard = mode.heard, note = it.note?.takeIf { note -> note != NO_TURNS } ?: NO_TURNS.takeIf { mode.heard.inTurns }) else it }
            return
        }
        // What plays goes on until the other voice is ready. Stopping for it would silence the player and close its sheet under the finger that chose (seen on the phone, 2026-12-22).
        if (outOfStep(current)) preparation.meanwhile(partsOf(PlaybackRequest.of(current).copy(heard = mode.heard)), ::changeOver)
    }

    // Changing what is heard, or between continuous sound and slices, needs another queue.
    private fun outOfStep(current: PlayerState.Playing): Boolean = current.heard != _mode.value.heard ||
        (current.heard.recitation && current.following && current.reciter.shape is AudioShape.PerSurah && current.queuedPerAyah != PlaybackQueueBuilder.slices(_mode.value))

    // Starts the ayah that is heard by now afresh, retaining the range/span round and pause. The mode may have been changed back in between.
    private fun changeOver() {
        followPosition()
        val current = _state.value as? PlayerState.Playing ?: return
        if (!current.sample && outOfStep(current)) resumeRequest(current, PlaybackRequest.of(current))
    }

    private val sleep = SleepClock(engine, scope)
    val sleepTimer: StateFlow<SleepTimer> = sleep.timer

    /** Pauses the recitation in [minutes] minutes, fading it out over the last seconds. Replaces a timer that runs. */
    fun sleepAfter(minutes: Int) = sleep.after(minutes)

    /** Stops the recitation when the surah that plays has ended, instead of going on or playing it again. Replaces a timer that runs. */
    fun sleepAtEndOfSurah() = sleep.atEndOfSurah()

    fun cancelSleepTimer() = sleep.cancel()

    init {
        memory?.let { scope.launch { it.follow(state) } }
        engine.listener = object : AudioEngine.Listener {
            override fun onItem(index: Int) = _state.update { current ->
                if (current !is PlayerState.Playing) return@update current
                if (current.queuedPerAyah) return@update current.atQueueIndex(index)
                if (current.times == null) return@update current
                check(index in 0 until current.rounds) { "Continuous recording queue index $index is outside ${current.rounds} rounds" }
                // One continuous clip per range round; its initial seek may be in the middle, so keep that ayah until position follows it.
                current.copy(round = index + 1, ayah = if (current.round == index + 1) current.ayah else AyahRef(current.ayah.surah, current.range.first))
            }

            override fun onPlayingChanged(isPlaying: Boolean) = _state.update { current ->
                if (current is PlayerState.Playing) current.copy(isPlaying = isPlaying) else current
            }

            override fun onBufferingChanged(isBuffering: Boolean) = _state.update { current ->
                if (current is PlayerState.Playing) current.copy(isBuffering = isBuffering) else current
            }

            override fun onEnded() = onQueueEnded()

            // One reading that is gone does not end the listening: the recitation goes on and the player says so. Heard alone, three in a row mean that the whole reading is gone, so it stops instead of asking for file after file.
            override fun onNotAtSource(index: Int): Boolean {
                val playing = _state.value as? PlayerState.Playing ?: return false
                val turn = playing.turns.getOrNull(index % playing.turns.size.coerceAtLeast(1)) ?: return false
                if (!turn.translation) return false
                val before = playing.turns.filter { it.ayah < turn.ayah }.takeLast(MOST_NOT_FOUND - 1).map { it.ayah }
                if (!playing.heard.recitation && before.size == MOST_NOT_FOUND - 1 && playing.notFound.containsAll(before)) return false
                _state.update { if (it is PlayerState.Playing) it.copy(notFound = (it.notFound + turn.ayah).distinct().sorted()) else it }
                return true
            }

            override fun onFailure(index: Int, reason: String) {
                followPosition() // The native source clock may have advanced while the screen was off.
                _state.update { current ->
                    val playing = current as? PlayerState.Playing ?: return@update current
                    val ayah = if (playing.queuedPerAyah) playing.atQueueIndex(index).ayah else playing.ayah
                    lastRequest = PlaybackRequest.of(playing).copy(ayah = ayah.ayah)
                    lastPlayWhenReady = playing.isPlaying
                    PlayerState.Problem(playing.reciter, ayah, PlayerQueueText.couldNotPlay(ayah, reason), retryable = true)
                }
            }
        }
    }

    /**
     * Plays [surah] in [reciter]'s voice from [ayah] on, to the surah's last ayah, which is number [ayahCount]. [surahName]
     * is the name the lock screen and the notification show.
     */
    fun playFrom(reciter: Reciter, surah: Int, surahName: String, ayah: Int, ayahCount: Int) {
        require(ayah in 1..ayahCount) { "Ayah $ayah is outside 1..$ayahCount" }
        start(PlaybackRequest(reciter, surah, surahName, ayah, ayahCount))
    }

    /**
     * Plays the ayat [first] to [last] of [surah] (feature A8), as many times as the mode says ([PlayMode.repeatRange]), and then stops: what the mode
     * does after a surah does not apply to a range. A single ayah is a range of one. [startAt] is the ayah to begin at, for a recitation that is moved to
     * another voice in the middle of a range. Whole-surah files require valid source timings for both boundaries.
     */
    fun playRange(reciter: Reciter, surah: Int, surahName: String, first: Int, last: Int, ayahCount: Int, startAt: Int = first) {
        require(first in 1..last && last <= ayahCount) { "The range $first to $last is outside 1..$ayahCount" }
        require(startAt in first..last) { "Ayah $startAt is outside the range $first to $last" }
        start(PlaybackRequest(reciter, surah, surahName, startAt, ayahCount, first..last, rounds = _mode.value.repeatRange.times, bounded = true))
    }

    /**
     * Plays a page or a juz (feature A8): the parts of [span] one after the other, from the ayah [startAt] of its part number [part], and as many times
     * as the mode says for a range ([PlayMode.repeatRange]), and then stops. What the mode does after a surah does not apply.
     * Every part's source and timing contract is checked before anything starts. A local-only platform needs every original
     * on the device; streaming can use its pinned provider route and may stop if that connection fails.
     */
    fun playSpan(reciter: Reciter, span: PlaySpan, part: Int = 0, startAt: Int? = null) {
        require(part in span.parts.indices) { "Part $part is outside the ${span.parts.size} parts of ${span.title}" }
        val first = startAt ?: span.parts[part].ayahs.first
        require(first in span.parts[part].ayahs) { "Ayah $first is outside the part ${span.parts[part].ayahs} of ${span.title}" }
        playSpanPart(reciter, SpanProgress(span, part, round = 1, rounds = _mode.value.repeatRange.times), first)
    }

    private fun preflightSpan(request: PlaybackRequest, span: PlaySpan): Boolean {
        for (part in span.parts) {
            val prepared = queues.build(request.ofPart(part), _mode.value)
            if (prepared is PlaybackQueue.Failed) { fail(prepared); return false }
        }
        return true
    }

    private fun playSpanPart(reciter: Reciter, progress: SpanProgress, startAt: Int = progress.span.parts[progress.part].ayahs.first) = start(partRequest(reciter, progress, startAt))

    private fun start(asked: PlaybackRequest, playWhenReady: Boolean = true) {
        // A hearing of a reciter is his voice alone, whatever is heard otherwise.
        val request = asked.copy(heard = if (asked.sample) Heard() else _mode.value.heard)
        lastRequest = request
        lastPlayWhenReady = playWhenReady
        val requests = partsOf(request)
        preparation.run(request, requests,
            waiting = { engine.stop(); _state.value = PlayerState.Preparing(request.reciter, AyahRef(request.surah, request.ayah)) },
            retrying = { retry -> _state.value = PlayerState.Preparing(request.reciter, AyahRef(request.surah, request.ayah), retry) },
            failed = { reason -> fail(PlaybackQueue.Failed(PlayerState.Problem(request.reciter, AyahRef(request.surah, request.ayah), reason, retryable = true))) },
            ready = { if (request.span == null || preflightSpan(request, request.span.span)) startReady(request, playWhenReady) })
    }

    private fun startReady(request: PlaybackRequest, playWhenReady: Boolean) {
        when (val prepared = queues.build(request, _mode.value)) {
            is PlaybackQueue.Failed -> fail(prepared)
            is PlaybackQueue.Ready -> {
                _state.value = prepared.state.copy(isPlaying = playWhenReady)
                _word.value = null
                engine.play(prepared.items, prepared.startIndex, prepared.startMillis, playWhenReady)
                prepareWhatFollows()
            }
        }
    }

    private fun prepareWhatFollows() {
        val playing = _state.value as? PlayerState.Playing ?: return
        requestAfter(playing)?.let { preparation.ahead(it.copy(heard = _mode.value.heard)) }
    }

    private fun fail(prepared: PlaybackQueue.Failed) {
        engine.stop()
        _state.value = prepared.problem
        _word.value = null
    }

    // A span over several surahs is prepared surah by surah.
    private fun partsOf(request: PlaybackRequest): List<PlaybackRequest> = request.span?.span?.parts?.map(request::ofPart) ?: listOf(request)

    private fun resumeRequest(current: PlayerState.Playing, request: PlaybackRequest) {
        start(request, playWhenReady = current.isPlaying)
    }

    /** Keeps the selected extent, completed rounds and pause when a different voice is chosen. Times are read for that voice. */
    fun changeReciter(reciter: Reciter, surahName: String) {
        preparation.current?.let { pending ->
            if (pending.reciter != reciter) start(pending.copy(reciter = reciter, surahName = surahName))
            return
        }
        _state.update { if (it is PlayerState.Resting) it.copy(reciter = reciter) else it }
        followPosition()
        val current = _state.value as? PlayerState.Playing ?: return
        if (current.reciter == reciter) return
        resumeRequest(current, PlaybackRequest.of(current).copy(reciter = reciter, surahName = surahName))
    }

    /**
     * A short hearing of [reciter] (feature A5): the whole of [surah] once, in its voice, and then the player closes. The mode that says what follows a
     * surah or how often to repeat a range does not apply, because the reader only wants to hear the voice. The screens pick a surah that has no lead-in
     * (Al-Fatiha) so that the files of this one surah are all that must be on the device.
     */
    fun playSample(reciter: Reciter, surah: Int, surahName: String, ayahCount: Int) {
        start(PlaybackRequest(reciter, surah, surahName, 1, ayahCount, sample = true))
    }

    /** True when this device holds what [playFrom] needs to play [surah] in [reciter]'s voice: every ayah file, or the file of the surah. */
    fun hasSurah(reciter: Reciter, surah: Int, ayahCount: Int): Boolean = when (reciter.shape) {
        AudioShape.PerAyah -> (1..ayahCount).all { library.fileOf(reciter, AyahRef(surah, it)) != null }
        is AudioShape.PerSurah -> library.surahFileOf(reciter, surah) != null
    }

    /**
     * Moves the shown ayah to where a recitation in one file per surah is now. The screens call this a few times a second
     * while the player shows such a recitation. Nothing changes for any other state.
     */
    fun followPosition() {
        val current = _state.value as? PlayerState.Playing
        val times = current?.times
        if (current == null || times == null || current.translating) {
            _word.value = null
            return
        }
        val position = engine.positionMillis()
        if (current.queuedPerAyah) {
            // One ayah cut out of its recording: the queue says which, and its words light up at the times of the recording as they always do.
            _word.value = wordAt(times, position, current.ayah)
            return
        }
        // A native ended callback may follow the exact exclusive end position; never mark an ayah outside this selection.
        val ayah = times.ayahAt(position).coerceIn(current.range)
        if (ayah != current.ayah.ayah) {
            _state.update { if (it is PlayerState.Playing && it.times == times) it.copy(ayah = AyahRef(it.ayah.surah, ayah)) else it }
        }
        // A word is shown only inside the ayah that is marked, so the two never disagree.
        _word.value = wordAt(times, position, AyahRef(current.ayah.surah, ayah))
    }

    private fun wordAt(times: AyahTimes, position: Long, ayah: AyahRef): LitWord? =
        times.words?.at(position)?.takeIf { it.ayah == ayah.ayah }?.let { LitWord(ayah, it.word, it.words) }

    val recordingClock = com.example.quran.core.audio.engine.RecordingClock(engine, state)

    /** Shows the recitation of an earlier visit where it stopped, without loading any of it. A player that holds something already (the widget was faster) keeps that. */
    fun rest(resting: PlayerState.Resting) {
        _state.compareAndSet(PlayerState.Idle, resting.copy(heard = _mode.value.heard))
    }

    // From here on it is an ordinary start, with its preparation and its messages when something is missing.
    private fun wake(resting: PlayerState.Resting, play: Boolean = true) = start(resting.request(_mode.value.repeatRange.times), play)

    /** Loads a recitation that rests and leaves it paused: the player menu, which the listener opens, needs a loaded one. Does nothing for any other state. */
    fun loadResting() {
        (_state.value as? PlayerState.Resting)?.let { wake(it, play = false) }
    }

    fun pause() = engine.pause()

    fun resume() {
        val resting = _state.value as? PlayerState.Resting
        if (resting != null) wake(resting) else engine.resume()
    }

    /** The play and pause button: pauses what plays, plays what is paused or rests. Does nothing when there is nothing to play. */
    fun toggle() {
        if (_state.value is PlayerState.Resting) return resume()
        val current = _state.value as? PlayerState.Playing ?: return
        if (current.isPlaying) pause() else resume()
    }

    fun skipToNext() = skipBy(1)

    fun skipToPrevious() = skipBy(-1)

    /**
     * Moves [ayahs] ayat on (a negative number moves back) within the surah, and stops at its first or last ayah, so ten
     * ayat on from the third-last is the last. In a page or a juz a move past the edge of a part goes into the next part, at its first ayah, or back into the
     * one before, at its last, and stops at the ends of the span. Nothing happens when nothing plays, when the surah plays whole without marks
     * or when the ayah would not change.
     */
    fun skipBy(ayahs: Int) {
        (_state.value as? PlayerState.Resting)?.let { return wake(it.movedBy(ayahs)) }
        followPosition() // Headset/session commands also arrive while the UI's follow-along timer is stopped.
        val current = _state.value as? PlayerState.Playing ?: return
        if (!current.following) return
        val target = current.ayah.ayah + ayahs
        val span = current.span
        when {
            // The next and previous buttons (and a headset's) play from the ayah they reach, as they always did; only the slider keeps a pause (goToAyah).
            target in current.range -> if (target != current.ayah.ayah) moveTo(current, target, play = true)
            span != null && target > current.range.last && !span.isLastPart -> playSpanPart(current.reciter, span.copy(part = span.part + 1))
            span != null && target < current.range.first && !span.isFirstPart -> {
                val before = span.copy(part = span.part - 1)
                playSpanPart(current.reciter, before, startAt = span.span.parts[before.part].ayahs.last)
            }
            else -> target.coerceIn(current.range).let { edge -> if (edge != current.ayah.ayah) moveTo(current, edge, play = true) }
        }
    }

    // Per ayah the engine jumps in its queue and reports the item. Per surah it seeks to the ayah's time and the ayah is set
    // here, because the position only catches up at the next call of followPosition. [play] false leaves a paused recitation paused.
    private fun moveTo(current: PlayerState.Playing, ayah: Int, play: Boolean) {
        val times = current.times
        if (current.queuedPerAyah) {
            engine.skipTo(current.queueIndexOf(ayah), play)
            return
        }
        checkNotNull(times) { "A followed continuous recording has no ayah timings: ${current.reciter.id}, ${current.ayah}" }
        engine.seekTo(times.startOf(ayah))
        if (play) engine.resume()
        _state.update { if (it is PlayerState.Playing && it.times == times) it.copy(ayah = AyahRef(it.ayah.surah, ayah)) else it }
    }

    // The last ayah has played. The mode may start the next recitation here, which is why the engine must not clean up after this call when it did.
    private fun onQueueEnded() {
        val ended = _state.value as? PlayerState.Playing
        if (ended == null || !playAfter(ended)) {
            _state.value = PlayerState.Idle
            _word.value = null
            cancelSleepTimer()
        }
    }

    private fun playAfter(ended: PlayerState.Playing): Boolean {
        if (sleepTimer.value == SleepTimer.AtEndOfSurah) return false
        val request = if (ended.span != null) ended.span.next()?.let { partRequest(ended.reciter, it) } else requestAfter(ended)
        start(request ?: return false)
        return true
    }

    private fun requestAfter(playing: PlayerState.Playing): PlaybackRequest? = requestAfter(playing, _mode.value.afterSurah, surahLookup)

    /** Ends playback and clears the player from the screen, also when it shows a problem. */
    fun stop() {
        preparation.cancel()
        lastRequest = null
        engine.stop()
        _state.value = PlayerState.Idle
        _word.value = null
        cancelSleepTimer()
    }

    /** Only a reader's explicit retry reopens a failed provider request; the range and current ayah are retained. */
    fun retry() {
        val problem = _state.value as? PlayerState.Problem ?: return
        if (problem.retryable) start(checkNotNull(lastRequest) { "A retryable playback failure has lost its request" }, lastPlayWhenReady)
    }

    /**
     * Goes to [ayah] of the surah that plays, which is what the ayah slider does: a recitation that plays goes on from there, a paused one stays paused there
     * (owner 2026-12-04: a slide that starts the recitation by itself was not intended).
     */
    fun goToAyah(ayah: Int) {
        followPosition()
        val current = _state.value as? PlayerState.Playing ?: return
        if (!current.following) return
        val target = ayah.coerceIn(current.range)
        if (target != current.ayah.ayah) moveTo(current, target, play = current.isPlaying)
    }
}

// Heard alone, this many translations in a row that are not at their source mean that the reading is gone.
private const val MOST_NOT_FOUND = 3
