package com.example.quran.core.audio

import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.audio.engine.AudioClip
import com.example.quran.core.model.AyahRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Playing a run of ayat, one ayah alone, and a run again and again (feature A8). */
class PlayRangeTest {
    private val engine = FakeAudioEngine()
    private val controller = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2)))
    private val reciter = Reciters.Alafasy

    private fun playing() = assertIs<PlayerState.Playing>(controller.state.value)

    private fun playRange(first: Int, last: Int, surah: Int = 2, voice: Reciter = reciter) =
        controller.playRange(voice, surah, "Al-Baqara", first, last, ayahCount = 286)

    @Test
    fun onlyTheFilesOfTheRangeAreQueuedAndItStartsAtItsFirstAyah() {
        playRange(34, 36)

        assertEquals(listOf("002034.mp3", "002035.mp3", "002036.mp3"), engine.files.map { it.substringAfterLast('/') })
        assertEquals(0, engine.index)
        val now = playing()
        assertEquals(AyahRef(2, 34), now.ayah)
        assertEquals(34..36, now.range)
        assertTrue(now.isRange)
        assertFalse(now.hasPrevious)
        assertTrue(now.hasNext)
    }

    @Test
    fun aRangeThatStartsAtTheFirstAyahIsLedByTheBismillahLikeTheWholeSurah() {
        playRange(1, 3)

        assertEquals(listOf("001001.mp3", "002001.mp3", "002002.mp3", "002003.mp3"), engine.files.map { it.substringAfterLast('/') })
        // The Bismillah and the ayah's own file are both ayah 1, then the numbers go on.
        engine.listener!!.onItem(1)
        assertEquals(AyahRef(2, 1), playing().ayah)
        engine.listener!!.onItem(2)
        assertEquals(AyahRef(2, 2), playing().ayah)
    }

    @Test
    fun aSingleAyahIsARangeOfOne() {
        playRange(255, 255)

        assertEquals(1, engine.files.size)
        assertTrue(engine.files.single().endsWith("002255.mp3"))
        assertFalse(playing().hasNext)
        assertFalse(playing().hasPrevious)
    }

    @Test
    fun movingByAyahsStopsAtTheEdgesOfTheRange() {
        playRange(34, 36)

        controller.skipBy(10)
        assertEquals(AyahRef(2, 36), playing().ayah)
        assertEquals(2, engine.index)

        controller.skipBy(-10)
        assertEquals(AyahRef(2, 34), playing().ayah)
        assertEquals(0, engine.index)
    }

    @Test
    fun aRangeThatRepeatsIsQueuedRoundAfterRoundAndSaysWhichRoundPlays() {
        controller.setMode(PlayMode(repeatRange = RepeatTimes.ThreeTimes))
        playRange(34, 35)

        assertEquals(listOf(34, 35, 34, 35, 34, 35), engine.files.map { it.substringAfterLast('/').substring(3, 6).toInt() })
        assertEquals(1, playing().round)
        assertEquals(3, playing().rounds)

        engine.listener!!.onItem(3)
        assertEquals(AyahRef(2, 35), playing().ayah)
        assertEquals(2, playing().round)

        engine.listener!!.onItem(4)
        assertEquals(AyahRef(2, 34), playing().ayah)
        assertEquals(3, playing().round)

        // A move inside the third round stays in it.
        controller.skipBy(1)
        assertEquals(5, engine.index)
    }

    @Test
    fun theLastAyahOfTheLastRoundEndsThePlayerWhateverHappensAfterASurah() {
        controller.surahLookup = SurahLookup { SurahSummary("Aal-i-Imraan", 200) }
        controller.setMode(PlayMode(afterSurah = AfterSurah.Continue))
        playRange(34, 36)

        engine.finish()

        assertEquals(PlayerState.Idle, controller.state.value)
    }

    @Test
    fun aRangeThatIsAllOfTheSurahPlaysLikeTheSurahAndGoesOnAfterIt() {
        controller.surahLookup = SurahLookup { SurahSummary("Al-Baqara", 286) }
        controller.setMode(PlayMode(afterSurah = AfterSurah.Repeat))
        controller.playRange(reciter, 1, "Al-Faatiha", 1, 7, ayahCount = 7)
        assertFalse(playing().isRange)

        engine.finish()

        // Played again, from the first ayah of the same surah.
        assertEquals(AyahRef(1, 1), playing().ayah)
    }

    @Test
    fun theEachAyahChoiceStillCountsInsideARange() {
        controller.setMode(PlayMode(repeatEach = RepeatTimes.Twice, repeatRange = RepeatTimes.Twice))
        playRange(34, 35)

        assertEquals(2, engine.repeatTimes)
        assertEquals(4, engine.files.size)
    }

    @Test
    fun aVoiceInOneFilePerSurahUsesTheSuppliedBoundsOfTheRange() {
        playRange(34, 36, voice = Reciters.RaadAlKurdi)

        assertEquals(AudioClip(330_000L, 359_000L), engine.items.single().clip)
        assertEquals(34..36, playing().range)
        assertEquals(330_000L, engine.position)
    }

    @Test
    fun aRangeOfAnotherVoiceStartsWhereTheOldOneWas() {
        playRange(34, 36)
        controller.skipBy(1)

        controller.playRange(Reciters.Husary, 2, "Al-Baqara", 34, 36, ayahCount = 286, startAt = playing().ayah.ayah)

        assertEquals(AyahRef(2, 35), playing().ayah)
        assertEquals(1, engine.index)
        assertTrue(engine.files.all { it.contains("husary") })
    }

    @Test
    fun audioThatIsNotOnTheDeviceIsAProblemTheReaderCanSee() {
        playRange(1, 2, surah = 3)

        assertIs<PlayerState.Problem>(controller.state.value)
    }

    @Test
    fun aRangeOutsideTheSurahOrBackwardsIsAMistakeOfTheCaller() {
        assertFailsWith<IllegalArgumentException> { playRange(36, 34) }
        assertFailsWith<IllegalArgumentException> { playRange(280, 287) }
        assertFailsWith<IllegalArgumentException> { controller.playRange(reciter, 2, "Al-Baqara", 34, 36, ayahCount = 286, startAt = 40) }
    }
}
