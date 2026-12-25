package com.example.quran.core.audio.queue

import com.example.quran.core.audio.AfterSurah
import com.example.quran.core.audio.PlayMode
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.SurahLookup
import com.example.quran.core.audio.SurahSummary
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.model.AyahRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The short hearing of a reciter (feature A5): the whole surah once, and then the player closes whatever the mode says. */
class SamplePlaybackTest {
    private val engine = FakeAudioEngine()
    private val controller = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2)))

    @Test
    fun aSamplePlaysTheWholeSurahOnceWithoutALeadInAndIsMarkedAsASample() {
        controller.playSample(Reciters.Alafasy, surah = 1, surahName = "Al-Fatiha", ayahCount = 7)

        // Al-Fatiha has no lead-in: its own seven files are the whole queue.
        assertEquals(7, engine.files.size)
        assertEquals("/audio/ar.alafasy-64kbps/001001.mp3", engine.files.first())
        assertEquals("/audio/ar.alafasy-64kbps/001007.mp3", engine.files.last())
        val playing = assertIs<PlayerState.Playing>(controller.state.value)
        assertTrue(playing.sample)
        assertEquals(AyahRef(1, 1), playing.ayah)
    }

    @Test
    fun aSampleEndsTheWayARangeDoesEvenWhenTheModeSaysToGoOnToTheNextSurah() {
        controller.surahLookup = SurahLookup { SurahSummary("Surah $it", 7) }
        controller.setMode(PlayMode(afterSurah = AfterSurah.Continue))
        controller.playSample(Reciters.Alafasy, surah = 1, surahName = "Al-Fatiha", ayahCount = 7)

        engine.finish()

        assertEquals(PlayerState.Idle, controller.state.value)
    }

    @Test
    fun aSurahPlayedWholeIsNotASampleAndGoesOnWhenTheModeSaysSo() {
        controller.surahLookup = SurahLookup { SurahSummary("Surah $it", 7) }
        controller.setMode(PlayMode(afterSurah = AfterSurah.Continue))
        controller.playFrom(Reciters.Alafasy, surah = 1, surahName = "Al-Fatiha", ayah = 1, ayahCount = 7)
        assertFalse(assertIs<PlayerState.Playing>(controller.state.value).sample)

        engine.finish()

        assertEquals(2, assertIs<PlayerState.Playing>(controller.state.value).ayah.surah)
    }

    @Test
    fun aSampleOfARecitationInOneFilePerSurahIsThatFile() {
        controller.playSample(Reciters.RaadAlKurdi, surah = 1, surahName = "Al-Fatiha", ayahCount = 7)

        assertEquals(1, engine.files.size)
        assertTrue(assertIs<PlayerState.Playing>(controller.state.value).sample)
    }

    @Test
    fun aSampleOfAVoiceThatIsNotOnTheDeviceSaysSoAndPlaysNothing() {
        val empty = PlaybackController(engine, FakeAudioLibrary(surahs = emptySet()))

        empty.playSample(Reciters.Alafasy, surah = 1, surahName = "Al-Fatiha", ayahCount = 7)

        assertTrue(assertIs<PlayerState.Problem>(empty.state.value).message.contains("not on this device"))
    }

    @Test
    fun theDeviceHasASurahOnlyWhenEveryFileOfItIs() {
        assertTrue(controller.hasSurah(Reciters.Alafasy, surah = 1, ayahCount = 7))
        assertFalse(controller.hasSurah(Reciters.Alafasy, surah = 3, ayahCount = 200))
        assertTrue(controller.hasSurah(Reciters.RaadAlKurdi, surah = 2, ayahCount = 286))
    }
}
