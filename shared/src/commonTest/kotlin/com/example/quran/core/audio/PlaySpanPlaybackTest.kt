package com.example.quran.core.audio

import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.audio.engine.AudioClip
import com.example.quran.core.model.AyahRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Playing a page or a juz, the parts of it one after the other (feature A8). Surah 2 has six ayat and surah 3 four in these tests. */
class PlaySpanPlaybackTest {
    private val engine = FakeAudioEngine()
    private val reciter = Reciters.Alafasy

    // The end of surah 2 and the start of surah 3, like a page that crosses from one surah into the next.
    private val span = PlaySpan("Page 9", listOf(SpanPart(2, 5..6, "Al-Baqara", 6), SpanPart(3, 1..2, "Aal-i-Imraan", 4)))

    private fun controllerWith(surahs: Set<Int> = setOf(1, 2, 3)) = PlaybackController(engine, FakeAudioLibrary(surahs))

    private fun PlaybackController.playing() = assertIs<PlayerState.Playing>(state.value)

    private fun queued() = engine.files.map { it.substringAfterLast('/').removeSuffix(".mp3") }

    @Test
    fun itStartsWithTheFirstPartAndQueuesOnlyItsFiles() {
        val controller = controllerWith()
        controller.playSpan(reciter, span)

        assertEquals(listOf("002005", "002006"), queued())
        val now = controller.playing()
        assertEquals(AyahRef(2, 5), now.ayah)
        assertEquals(5..6, now.range)
        assertEquals(SpanProgress(span, part = 0, round = 1, rounds = 1), now.span)
        assertFalse(now.hasPrevious)
        assertTrue(now.hasNext)
    }

    @Test
    fun whenAPartEndsTheNextPartPlaysWithTheBismillahLikeAnyOtherSurahThatStartsAtItsFirstAyah() {
        val controller = controllerWith()
        controller.playSpan(reciter, span)

        engine.finish()

        assertEquals(listOf("001001", "003001", "003002"), queued())
        val now = controller.playing()
        assertEquals(AyahRef(3, 1), now.ayah)
        assertEquals(1, now.span?.part)
        // Ayah 3:1 has the previous part behind it and the next ayah of its own part ahead; only the very last ayah has nothing after it.
        assertTrue(now.hasPrevious)
        assertTrue(now.hasNext)
        controller.skipBy(1)
        assertFalse(controller.playing().hasNext)
    }

    @Test
    fun afterTheLastPartThePlayerClosesWhateverIsChosenForAfterASurah() {
        val controller = controllerWith()
        controller.surahLookup = SurahLookup { SurahSummary("Next", 10) }
        controller.setMode(PlayMode(afterSurah = AfterSurah.Continue))
        controller.playSpan(reciter, span)

        engine.finish()
        engine.finish()

        assertEquals(PlayerState.Idle, controller.state.value)
    }

    @Test
    fun aSpanThatRepeatsStartsAgainAtItsFirstPartRoundAfterRound() {
        val controller = controllerWith()
        controller.setMode(PlayMode(repeatRange = RepeatTimes.Twice))
        controller.playSpan(reciter, span)
        assertEquals(2, controller.playing().span?.rounds)

        engine.finish()
        engine.finish()

        val second = controller.playing()
        assertEquals(AyahRef(2, 5), second.ayah)
        assertEquals(SpanProgress(span, part = 0, round = 2, rounds = 2), second.span)

        engine.finish()
        engine.finish()
        assertEquals(PlayerState.Idle, controller.state.value)
    }

    @Test
    fun aStepPastTheEdgeOfAPartGoesIntoTheNextPartAndBackIntoThePreviousOne() {
        val controller = controllerWith()
        controller.playSpan(reciter, span, startAt = 6)

        controller.skipBy(1)
        assertEquals(AyahRef(3, 1), controller.playing().ayah)
        assertEquals(1, controller.playing().span?.part)

        controller.skipBy(-1)
        assertEquals(AyahRef(2, 6), controller.playing().ayah)
        assertEquals(0, controller.playing().span?.part)
    }

    @Test
    fun aStepInsideAPartStaysInThePart() {
        val controller = controllerWith()
        controller.playSpan(reciter, span)

        controller.skipBy(1)

        assertEquals(AyahRef(2, 6), controller.playing().ayah)
        assertEquals(1, engine.index)
        assertEquals(listOf("002005", "002006"), queued())
    }

    @Test
    fun theEndsOfTheSpanStopAStep() {
        val controller = controllerWith()
        controller.playSpan(reciter, span, part = 1)

        controller.skipBy(10)
        assertEquals(AyahRef(3, 2), controller.playing().ayah)
        controller.skipBy(-1)
        controller.skipBy(-1)
        assertEquals(AyahRef(2, 6), controller.playing().ayah)
        controller.skipBy(-10)
        assertEquals(AyahRef(2, 5), controller.playing().ayah)
    }

    @Test
    fun aSpanOfAnotherVoiceStartsInTheSamePartAtTheSameAyah() {
        val controller = controllerWith()
        controller.playSpan(reciter, span, part = 1, startAt = 2)

        controller.playSpan(Reciters.Husary, span, part = 1, startAt = 2)

        assertEquals(Reciters.Husary, controller.playing().reciter)
        assertEquals(AyahRef(3, 2), controller.playing().ayah)
        assertEquals(1, controller.playing().span?.part)
    }

    @Test
    fun theProgressRunsThroughTheWholeSpan() {
        val controller = controllerWith()
        controller.playSpan(reciter, span)
        assertEquals(0.25f, controller.playing().progress)

        engine.finish()
        assertEquals(0.75f, controller.playing().progress)
    }

    @Test
    fun nothingStartsWhenAnAyahOfALaterPartIsNotOnTheDevice() {
        val controller = controllerWith(surahs = setOf(1, 2))
        controller.playSpan(reciter, span)

        val problem = assertIs<PlayerState.Problem>(controller.state.value)
        assertEquals(AyahRef(3, 1), problem.ayah)
        assertTrue(problem.message.contains("not on this device"), problem.message)
        assertTrue(engine.files.isEmpty())
    }

    @Test
    fun aVoiceInOneFilePerSurahPlaysTheBoundedPartsOfAPage() {
        val controller = controllerWith()
        controller.playSpan(Reciters.RaadAlKurdi, span)

        assertEquals(AudioClip(40_000L, 59_000L), engine.items.single().clip)
        engine.finish()
        assertEquals(AudioClip(0L, 19_000L), engine.items.single().clip)
        assertEquals(AyahRef(3, 1), controller.playing().ayah)
    }

    @Test
    fun aSleepTimerAtTheEndOfTheSurahStopsAtTheEndOfThePartThatPlays() {
        val controller = controllerWith()
        controller.playSpan(reciter, span)
        controller.sleepAtEndOfSurah()

        engine.finish()

        assertEquals(PlayerState.Idle, controller.state.value)
    }
}
