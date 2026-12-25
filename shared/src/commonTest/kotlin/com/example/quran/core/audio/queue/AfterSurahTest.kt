package com.example.quran.core.audio.queue

import com.example.quran.core.audio.AfterSurah
import com.example.quran.core.audio.PlayMode
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.RepeatTimes
import com.example.quran.core.audio.SurahLookup
import com.example.quran.core.audio.SurahSummary
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.model.AyahRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** What the player does when the last ayah of a surah has played (feature A8). */
class AfterSurahTest {
    private val engine = FakeAudioEngine()
    private val controller = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2, 114)))
    private val lookup = SurahLookup { number ->
        when (number) {
            1 -> SurahSummary("Al-Faatiha", 7)
            2 -> SurahSummary("Al-Baqara", 286)
            3 -> SurahSummary("Aal-i-Imraan", 200)
            114 -> SurahSummary("An-Naas", 6)
            else -> error("The test has no surah $number")
        }
    }

    private fun playing() = assertIs<PlayerState.Playing>(controller.state.value)

    private fun playAlFatiha(reciter: Reciter = Reciters.Alafasy) = controller.playFrom(reciter, 1, "Al-Faatiha", 1, 7)

    @Test
    fun theDefaultIsToGoOn() {
        controller.surahLookup = lookup
        playAlFatiha()

        engine.finish()

        assertEquals(AyahRef(2, 1), playing().ayah)
    }

    @Test
    fun aListenerWhoChoseStopHearsTheSurahEnd() {
        controller.surahLookup = lookup
        controller.setMode(PlayMode(AfterSurah.Stop))
        playAlFatiha()

        engine.finish()

        assertEquals(PlayerState.Idle, controller.state.value)
    }

    @Test
    fun goingOnStartsTheNextSurahFromItsFirstAyahInTheSameVoice() {
        controller.surahLookup = lookup
        controller.setMode(PlayMode(AfterSurah.Continue))
        playAlFatiha(Reciters.Husary)

        engine.finish()

        val now = playing()
        assertEquals(AyahRef(2, 1), now.ayah)
        assertEquals(286, now.ayahCount)
        assertEquals(Reciters.Husary, now.reciter)
        assertTrue(engine.files.all { it.contains("ar.husary-64kbps") })
        assertEquals("Al-Baqara · Bismillah", engine.items[0].title)
        assertEquals(false, engine.stopped)
    }

    @Test
    fun repeatingStartsTheSameSurahAgain() {
        controller.surahLookup = lookup
        controller.setMode(PlayMode(AfterSurah.Repeat))
        playAlFatiha()

        engine.finish()

        assertEquals(AyahRef(1, 1), playing().ayah)
        assertEquals(7, engine.files.size)
    }

    @Test
    fun afterTheLastSurahOfTheQuranThePlayerClosesWhateverTheMode() {
        controller.surahLookup = lookup
        controller.setMode(PlayMode(AfterSurah.Continue))
        controller.playFrom(Reciters.Alafasy, 114, "An-Naas", 1, 6)

        engine.finish()

        assertEquals(PlayerState.Idle, controller.state.value)
    }

    @Test
    fun aNextSurahWhoseAudioIsNotOnTheDeviceIsAProblemTheReaderCanSee() {
        // The library holds 1, 2 and 114 only, so going on from 2 reaches 3.
        controller.surahLookup = lookup
        controller.setMode(PlayMode(AfterSurah.Continue))
        controller.playFrom(Reciters.Alafasy, 2, "Al-Baqara", 1, 286)

        engine.finish()

        val problem = assertIs<PlayerState.Problem>(controller.state.value)
        assertEquals(AyahRef(3, 1), problem.ayah)
    }

    @Test
    fun withoutTheSurahNamesAGoingOnModeJustEnds() {
        controller.setMode(PlayMode(AfterSurah.Continue))
        playAlFatiha()

        engine.finish()

        assertEquals(PlayerState.Idle, controller.state.value)
    }

    @Test
    fun aRecitationInOneFilePerSurahGoesOnToo() {
        controller.surahLookup = lookup
        controller.setMode(PlayMode(AfterSurah.Continue))
        playAlFatiha(Reciters.RaadAlKurdi)

        engine.finish()

        val now = playing()
        assertEquals(AyahRef(2, 1), now.ayah)
        assertEquals(1, engine.items.size)
        assertTrue(engine.files.single().endsWith("002.mp3"))
    }

    @Test
    fun theRepeatChoiceIsHandedToTheEngine() {
        controller.setMode(PlayMode(repeatEach = RepeatTimes.ThreeTimes))
        assertEquals(3, engine.repeatTimes)

        controller.setMode(PlayMode(afterSurah = AfterSurah.Continue))
        assertEquals(1, engine.repeatTimes)
    }
}
