package com.example.quran.core.audio.sleep

import com.example.quran.core.audio.AfterSurah
import com.example.quran.core.audio.PlayMode
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.SurahLookup
import com.example.quran.core.audio.SurahSummary
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The sleep timer (feature A11). Time is virtual: ten minutes pass in the test without waiting. */
@OptIn(ExperimentalCoroutinesApi::class)
class SleepTimerTest {
    private val engine = FakeAudioEngine()
    private val lookup = SurahLookup { number -> if (number == 2) SurahSummary("Al-Baqara", 286) else SurahSummary("Al-Faatiha", 7) }

    private fun TestScope.startPlaying() = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2)), backgroundScope).also {
        it.surahLookup = lookup
        it.playFrom(Reciters.Alafasy, 1, "Al-Faatiha", 1, 7)
    }

    private fun TestScope.pass(seconds: Int) {
        advanceTimeBy(seconds * 1_000L)
        runCurrent()
    }

    @Test
    fun theTimerCountsDownEverySecond() = runTest {
        val controller = startPlaying()

        controller.sleepAfter(10)
        assertEquals(SleepTimer.Counting(600, 10), controller.sleepTimer.value)

        pass(60)
        assertEquals(SleepTimer.Counting(540, 10), controller.sleepTimer.value)
        assertFalse(engine.paused)
    }

    @Test
    fun theRecitationPausesWhenTheTimeIsUpAndCanBeTakenUpAgainAtFullVolume() = runTest {
        val controller = startPlaying()

        controller.sleepAfter(10)
        pass(600)

        assertTrue(engine.paused)
        assertEquals(1f, engine.playerVolume)
        assertEquals(SleepTimer.Off, controller.sleepTimer.value)
        // Paused, not stopped: the reader can press play.
        assertTrue(controller.state.value is PlayerState.Playing)
    }

    @Test
    fun theSoundFadesOutOverTheLastSeconds() = runTest {
        val controller = startPlaying()

        controller.sleepAfter(10)
        pass(600 - SLEEP_FADE_SECONDS - 1)
        assertEquals(1f, engine.playerVolume, "Full volume until the fade starts")

        pass(SLEEP_FADE_SECONDS / 2 + 1)
        assertEquals(0.5f, engine.playerVolume, 0.001f)

        pass(SLEEP_FADE_SECONDS)
        assertEquals(1f, engine.playerVolume, "Back to full volume once paused, for the next time")
    }

    @Test
    fun cancellingKeepsTheRecitationPlayingAtFullVolume() = runTest {
        val controller = startPlaying()
        controller.sleepAfter(10)
        pass(595)
        assertTrue(engine.playerVolume < 1f)

        controller.cancelSleepTimer()
        pass(600)

        assertEquals(SleepTimer.Off, controller.sleepTimer.value)
        assertEquals(1f, engine.playerVolume)
        assertFalse(engine.paused)
    }

    @Test
    fun aNewTimerReplacesTheOneThatRuns() = runTest {
        val controller = startPlaying()
        controller.sleepAfter(10)
        pass(60)

        controller.sleepAfter(20)
        pass(600)

        assertEquals(SleepTimer.Counting(1_200 - 600, 20), controller.sleepTimer.value)
        assertFalse(engine.paused, "The first timer's ten minutes are over but it was replaced")
    }

    @Test
    fun stoppingThePlayerCancelsTheTimer() = runTest {
        val controller = startPlaying()
        controller.sleepAfter(10)

        controller.stop()
        pass(600)

        assertEquals(SleepTimer.Off, controller.sleepTimer.value)
        assertFalse(engine.paused)
    }

    @Test
    fun endOfSurahStopsEvenWhenTheModeGoesOn() = runTest {
        val controller = startPlaying()
        controller.setMode(PlayMode(AfterSurah.Continue))
        controller.sleepAtEndOfSurah()
        assertEquals(SleepTimer.AtEndOfSurah, controller.sleepTimer.value)

        engine.finish()

        assertEquals(PlayerState.Idle, controller.state.value)
        assertEquals(SleepTimer.Off, controller.sleepTimer.value)
    }

    @Test
    fun endOfSurahAlsoBeatsPlayingTheSurahAgain() = runTest {
        val controller = startPlaying()
        controller.setMode(PlayMode(AfterSurah.Repeat))
        controller.sleepAtEndOfSurah()

        engine.finish()

        assertEquals(PlayerState.Idle, controller.state.value)
    }

    @Test
    fun aTimerOfNoMinutesIsRefused() = runTest {
        val controller = startPlaying()

        assertFailsWith<IllegalArgumentException> { controller.sleepAfter(0) }
    }
}
