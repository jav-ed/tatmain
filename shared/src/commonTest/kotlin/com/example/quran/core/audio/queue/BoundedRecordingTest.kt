package com.example.quran.core.audio.queue

import com.example.quran.core.audio.PlayMode
import com.example.quran.core.audio.PlaySpan
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.RepeatTimes
import com.example.quran.core.audio.SpanPart
import com.example.quran.core.audio.SpanProgress
import com.example.quran.core.audio.engine.AudioClip
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.model.AyahRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Benefit 9/10: incorrect source bounds or lost rounds silently play the wrong selection. These fast controller
 * cases cover state transitions, source-timing retention and preflight; native clipping still needs device proof.
 */
class BoundedRecordingTest {
    private val engine = FakeAudioEngine()
    private val controller = PlaybackController(engine, FakeAudioLibrary(setOf(1, 2, 3, 22, 23)))
    private val raad = Reciters.RaadAlKurdi
    private val page = PlaySpan("Page 9", listOf(SpanPart(2, 5..6, "Second", 6), SpanPart(3, 1..2, "Third", 4)))

    private fun playing() = assertIs<PlayerState.Playing>(controller.state.value)

    @Test
    fun aContinuousRangeUsesTheSourceEndAndAdvancesItsRangeRound() {
        controller.setMode(PlayMode(repeatRange = RepeatTimes.ThreeTimes))
        controller.playRange(raad, 1, "First", 3, 4, 7)

        assertEquals(List(3) { AudioClip(20_000L, 39_000L) }, engine.items.map { it.clip })
        assertTrue(engine.items.none { it.repeatableAyah })
        engine.skipTo(1, play = true)
        engine.position = 35_000L
        controller.followPosition()
        assertEquals(2, playing().round)
        assertEquals(AyahRef(1, 4), playing().ayah)
        engine.position = 39_000L
        controller.followPosition()
        assertEquals(AyahRef(1, 4), playing().ayah)
        engine.skipTo(2, play = true)
        engine.finish()
        assertEquals(PlayerState.Idle, controller.state.value)
    }

    @Test
    fun repeatingEachAyahUsesSlicesWithinEachRangeRound() {
        controller.setMode(PlayMode(repeatEach = RepeatTimes.Twice, repeatRange = RepeatTimes.ThreeTimes))
        controller.playRange(raad, 1, "First", 3, 4, 7)

        assertEquals(List(3) { listOf(AudioClip(20_000L, 29_000L), AudioClip(30_000L, 39_000L)) }.flatten(), engine.items.map { it.clip })
        assertTrue(engine.items.all { it.repeatableAyah })
        assertEquals(2, engine.repeatTimes)
        engine.skipTo(3, play = true)
        engine.position = 0L // A queue-indexed slice follows its item, never a transient seek position.
        controller.followPosition()
        assertEquals(AyahRef(1, 4), playing().ayah)
        assertEquals(2, playing().round)
    }

    @Test
    fun aPausedVoiceChangeRetainsCompletedRangeRoundsAcrossRecordingShapes() {
        controller.setMode(PlayMode(repeatRange = RepeatTimes.ThreeTimes))
        controller.playRange(raad, 1, "First", 3, 4, 7)
        engine.skipTo(2, play = true)
        engine.position = 35_000L
        controller.followPosition()
        controller.pause()

        controller.changeReciter(Reciters.Husary, "First")

        assertEquals(AyahRef(1, 4), playing().ayah)
        assertEquals(3, playing().round)
        assertEquals(3, playing().rounds)
        assertEquals(5, engine.index)
        assertFalse(playing().isPlaying)
        assertTrue(engine.paused)
    }

    @Test
    fun switchingRepeatShapeKeepsThePauseAndRangeRound() {
        controller.setMode(PlayMode(repeatRange = RepeatTimes.ThreeTimes))
        controller.playRange(raad, 1, "First", 3, 4, 7)
        engine.skipTo(1, play = true)
        controller.pause()

        controller.setMode(PlayMode(repeatEach = RepeatTimes.Twice, repeatRange = RepeatTimes.Once))

        assertTrue(playing().sliced)
        assertEquals(2, playing().round)
        assertEquals(3, playing().rounds) // A new range-repeat choice applies to the next selection.
        assertTrue(engine.paused)
        controller.setMode(PlayMode())
        assertFalse(playing().sliced)
        assertEquals(2, playing().round)
        assertTrue(engine.paused)
    }

    @Test
    fun aVoiceChangeKeepsTheWholeSpanRoundAndPart() {
        controller.setMode(PlayMode(repeatRange = RepeatTimes.Twice))
        controller.playSpan(Reciters.Alafasy, page)
        engine.finish()
        engine.finish()
        controller.pause()

        controller.changeReciter(raad, "Second")

        assertEquals(SpanProgress(page, part = 0, round = 2, rounds = 2), playing().span)
        assertEquals(AudioClip(40_000L, 59_000L), engine.items.single().clip)
        assertTrue(engine.paused)
        controller.sleepAtEndOfSurah()
        engine.finish()
        assertEquals(PlayerState.Idle, controller.state.value)
    }

    @Test
    fun rejectedTimesInALaterPartPreventTheWholeSpanFromStarting() {
        // The parts of a span follow each other (PlaySpan checks it), so the untimed surah 23 comes right after surah 22, which has times.
        val mixed = PlaySpan("Selected span", listOf(SpanPart(22, 77..78, "First", 78), SpanPart(23, 1..2, "Untimed", 118)))
        controller.playSpan(raad, mixed)

        val problem = assertIs<PlayerState.Problem>(controller.state.value)
        assertEquals(AyahRef(23, 1), problem.ayah)
        assertTrue(problem.message.contains("no usable ayah timings"))
        assertTrue(engine.items.isEmpty())
    }

    @Test
    fun aSampleAndAKnownUntimedWholeSurahNeverLoopAsOneAyah() {
        controller.setMode(PlayMode(repeatEach = RepeatTimes.TenTimes, repeatRange = RepeatTimes.ThreeTimes))
        controller.playSample(raad, 1, "First", 7)
        assertEquals(null, engine.items.single().clip)
        assertFalse(engine.items.single().repeatableAyah)
        engine.finish()
        assertEquals(PlayerState.Idle, controller.state.value)

        controller.playFrom(raad, 23, "Untimed", 5, 118)
        assertFalse(playing().following)
        assertFalse(engine.items.single().repeatableAyah)
    }
}
