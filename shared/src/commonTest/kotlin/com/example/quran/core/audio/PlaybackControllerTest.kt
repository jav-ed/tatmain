package com.example.quran.core.audio

import com.example.quran.core.audio.engine.AudioItem
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.model.AyahRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PlaybackControllerTest {
    private val engine = FakeAudioEngine()
    private val controller = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2, 9)))
    private val reciter = Reciters.Alafasy

    private fun playing() = assertIs<PlayerState.Playing>(controller.state.value)

    @Test
    fun startsIdle() {
        assertEquals(PlayerState.Idle, controller.state.value)
    }

    @Test
    fun playFromQueuesTheWholeSurahAndStartsAtTheAyah() {
        controller.playFrom(reciter, surah = 2, surahName = "Al-Baqara", ayah = 34, ayahCount = 286)

        // The Bismillah of 1:1 leads the queue, so the file of ayah 34 is at 34.
        assertEquals(287, engine.files.size)
        assertEquals("/audio/ar.alafasy-64kbps/001001.mp3", engine.files[0])
        assertEquals(34, engine.index)
        assertEquals("/audio/ar.alafasy-64kbps/002034.mp3", engine.files[34])
        // The lock screen and the notification show a title and the reciter for each file.
        assertEquals(AudioItem("/audio/ar.alafasy-64kbps/002034.mp3", "Al-Baqara · ayah 34", "Mishary Alafasy", reciter.id), engine.items[34])
        assertEquals("Al-Baqara · Bismillah", engine.items[0].title)
        val turns = listOf(QueueTurn(1)) + (1..286).map { QueueTurn(it) } // The Bismillah belongs to ayah 1.
        assertEquals(PlayerState.Playing(reciter, AyahRef(2, 34), 286, isPlaying = true, turns = turns, surahName = "Al-Baqara"), controller.state.value)
    }

    @Test
    fun fromTheFirstAyahTheBismillahIsHeardFirstAndStaysAyahOne() {
        controller.playFrom(reciter, surah = 2, surahName = "Al-Baqara", ayah = 1, ayahCount = 286)
        assertEquals(0, engine.index)

        // The Bismillah, then the ayah's own file: both are ayah 1, and then the numbers go on.
        engine.listener!!.onItem(1)
        assertEquals(AyahRef(2, 1), playing().ayah)
        engine.listener!!.onItem(2)
        assertEquals(AyahRef(2, 2), playing().ayah)
    }

    @Test
    fun skippingBackFromTheSecondAyahGoesToTheBismillah() {
        controller.playFrom(reciter, surah = 2, surahName = "Al-Baqara", ayah = 2, ayahCount = 286)

        controller.skipToPrevious()

        assertEquals(0, engine.index)
        assertEquals(AyahRef(2, 1), playing().ayah)
    }

    @Test
    fun surahsWithoutABismillahInTheirFirstAyahHaveNoLeadIn() {
        controller.playFrom(reciter, surah = 9, surahName = "Al-Baqara", ayah = 1, ayahCount = 129)

        assertEquals(129, engine.files.size)
        assertEquals("/audio/ar.alafasy-64kbps/009001.mp3", engine.files[0])
        assertEquals(playing().ayahCount, playing().turns.size)
    }

    @Test
    fun fileNamesPadSurahAndAyahToThreeDigits() {
        assertEquals("001001.mp3", reciter.fileName(AyahRef(1, 1)))
        assertEquals("114006.mp3", reciter.fileName(AyahRef(114, 6)))
        assertEquals("002255.mp3", reciter.fileName(AyahRef(2, 255)))
    }

    @Test
    fun theShownAyahFollowsTheEngine() {
        controller.playFrom(reciter, surah = 1, surahName = "Al-Baqara", ayah = 1, ayahCount = 7)

        engine.listener!!.onItem(3)

        assertEquals(AyahRef(1, 4), playing().ayah)
    }

    @Test
    fun toggleSwitchesBetweenPauseAndPlay() {
        controller.playFrom(reciter, surah = 1, surahName = "Al-Baqara", ayah = 1, ayahCount = 7)

        controller.toggle()
        assertTrue(engine.paused)
        assertEquals(false, playing().isPlaying)

        controller.toggle()
        assertEquals(false, engine.paused)
        assertEquals(true, playing().isPlaying)
    }

    @Test
    fun skippingMovesOneAyahEitherWay() {
        controller.playFrom(reciter, surah = 1, surahName = "Al-Baqara", ayah = 3, ayahCount = 7)

        controller.skipToNext()
        assertEquals(AyahRef(1, 4), playing().ayah)
        controller.skipToPrevious()
        controller.skipToPrevious()
        assertEquals(AyahRef(1, 2), playing().ayah)
    }

    // The ayah slider moves a paused recitation without starting it, and one that plays goes on from the new ayah (owner, 2026-12-04).
    @Test
    fun theSliderKeepsAPausedRecitationPaused() {
        controller.playFrom(reciter, surah = 2, surahName = "Al-Baqara", ayah = 3, ayahCount = 286)
        controller.toggle()

        controller.goToAyah(120)
        assertEquals(AyahRef(2, 120), playing().ayah)
        assertTrue(engine.paused)
        assertEquals(false, playing().isPlaying)

        controller.toggle()
        controller.goToAyah(10)
        assertEquals(AyahRef(2, 10), playing().ayah)
        assertEquals(true, playing().isPlaying)
    }

    @Test
    fun skippingStopsAtBothEndsOfTheSurah() {
        controller.playFrom(reciter, surah = 1, surahName = "Al-Baqara", ayah = 1, ayahCount = 7)
        assertEquals(false, playing().hasPrevious)
        controller.skipToPrevious()
        assertEquals(AyahRef(1, 1), playing().ayah)

        engine.listener!!.onItem(6)
        assertEquals(false, playing().hasNext)
        controller.skipToNext()
        assertEquals(AyahRef(1, 7), playing().ayah)
    }

    @Test
    fun finishingTheSurahClearsThePlayer() {
        controller.playFrom(reciter, surah = 1, surahName = "Al-Baqara", ayah = 1, ayahCount = 7)

        engine.finish()

        assertEquals(PlayerState.Idle, controller.state.value)
    }

    @Test
    fun stopClearsThePlayerAndTheEngine() {
        controller.playFrom(reciter, surah = 1, surahName = "Al-Baqara", ayah = 1, ayahCount = 7)

        controller.stop()

        assertEquals(PlayerState.Idle, controller.state.value)
        assertTrue(engine.stopped)
    }

    @Test
    fun aSurahThatIsNotOnTheDeviceIsAProblemTheReaderCanSee() {
        controller.playFrom(reciter, surah = 3, surahName = "Al-Baqara", ayah = 1, ayahCount = 200)

        val problem = assertIs<PlayerState.Problem>(controller.state.value)
        assertEquals(AyahRef(3, 1), problem.ayah)
        assertEquals("The audio of Mishary Alafasy for 3:1 is not on this device yet", problem.message)
        assertEquals(emptyList(), engine.files)
    }

    @Test
    fun aFailingFileBecomesAProblemAtItsAyah() {
        controller.playFrom(reciter, surah = 1, surahName = "Al-Baqara", ayah = 1, ayahCount = 7)

        engine.fail(index = 4, reason = "decoder error")

        val problem = assertIs<PlayerState.Problem>(controller.state.value)
        assertEquals(AyahRef(1, 5), problem.ayah)
        assertEquals("Could not play 1:5: decoder error", problem.message)
    }

    @Test
    fun lateReportsAfterStopChangeNothing() {
        controller.playFrom(reciter, surah = 1, surahName = "Al-Baqara", ayah = 1, ayahCount = 7)
        controller.stop()

        engine.listener!!.onItem(2)
        engine.listener!!.onPlayingChanged(true)

        assertEquals(PlayerState.Idle, controller.state.value)
    }

    @Test
    fun anAyahOutsideTheSurahIsRejected() {
        assertFailsWith<IllegalArgumentException> { controller.playFrom(reciter, surah = 1, surahName = "Al-Baqara", ayah = 8, ayahCount = 7) }
    }

    @Test
    fun skippingByFiveOrTenMovesThatManyAyahsAndStopsAtTheEnds() {
        controller.playFrom(reciter, surah = 2, surahName = "Al-Baqara", ayah = 3, ayahCount = 286)

        controller.skipBy(5)
        assertEquals(AyahRef(2, 8), playing().ayah)
        // The Bismillah leads the queue, so ayah 8 is the file at 8.
        assertEquals(8, engine.index)

        controller.skipBy(-10)
        assertEquals(AyahRef(2, 1), playing().ayah)
        assertEquals(0, engine.index)

        controller.playFrom(reciter, surah = 2, surahName = "Al-Baqara", ayah = 284, ayahCount = 286)
        controller.skipBy(10)
        assertEquals(AyahRef(2, 286), playing().ayah)
        controller.skipBy(10)
        assertEquals(AyahRef(2, 286), playing().ayah)
    }
}
