package com.example.quran.core.audio.queue

import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.engine.AudioItem
import com.example.quran.core.audio.engine.RecordingTime
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.model.AyahRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * A recitation in one file per surah (Raad Al-Kurdi): one item, a start at the time of the ayah, and the shown ayah read
 * off the position. The fake library starts every ayah ten seconds after the one before, so ayah 3 starts at 20 seconds.
 */
class PerSurahPlaybackTest {
    private val engine = FakeAudioEngine()
    private val raad = Reciters.RaadAlKurdi
    private val perSurah = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2, 23)))

    private fun perSurahPlaying() = assertIs<PlayerState.Playing>(perSurah.state.value)

    @Test
    fun aRecitationPerSurahIsOneFileStartedAtTheTimeOfTheAyah() {
        perSurah.playFrom(raad, surah = 2, surahName = "Al-Baqara", ayah = 3, ayahCount = 286)

        // The item also says where every ayah starts, for the next and previous buttons of a notification.
        assertEquals(listOf(AudioItem("/audio/raad-kurdi-r1/002.mp3", "Al-Baqara", "Raad Al-Kurdi", raad.id, ayahStarts = List(286) { it * 10_000L })), engine.items)
        assertEquals(20_000L, engine.position)
        assertEquals(AyahRef(2, 3), perSurahPlaying().ayah)
        assertTrue(perSurahPlaying().following)
    }

    @Test
    fun fromTheFirstAyahTheFileStartsAtItsBeginning() {
        perSurah.playFrom(raad, surah = 2, surahName = "Al-Baqara", ayah = 1, ayahCount = 286)

        assertEquals(0L, engine.position)
        assertEquals(AyahRef(2, 1), perSurahPlaying().ayah)
    }

    @Test
    fun theShownAyahFollowsThePositionWhenAskedAndNotTheQueue() {
        perSurah.playFrom(raad, surah = 2, surahName = "Al-Baqara", ayah = 3, ayahCount = 286)
        // The engine reports its one item, which says nothing about the ayah.
        engine.listener!!.onItem(0)
        assertEquals(AyahRef(2, 3), perSurahPlaying().ayah)

        engine.position = 45_000L
        perSurah.followPosition()

        assertEquals(AyahRef(2, 5), perSurahPlaying().ayah)
    }

    @Test
    fun theSliderSeeksAPausedRecitationWithoutStartingIt() {
        perSurah.playFrom(raad, surah = 2, surahName = "Al-Baqara", ayah = 3, ayahCount = 286)
        perSurah.toggle()

        perSurah.goToAyah(120)
        assertEquals(1_190_000L, engine.position)
        assertEquals(AyahRef(2, 120), perSurahPlaying().ayah)
        assertTrue(engine.paused)
    }

    @Test
    fun skippingSeeksToTheTimeOfTheNextAndPreviousAyah() {
        perSurah.playFrom(raad, surah = 2, surahName = "Al-Baqara", ayah = 3, ayahCount = 286)

        perSurah.skipToNext()
        assertEquals(30_000L, engine.position)
        assertEquals(AyahRef(2, 4), perSurahPlaying().ayah)

        perSurah.skipToPrevious()
        perSurah.skipToPrevious()
        assertEquals(10_000L, engine.position)
        assertEquals(AyahRef(2, 2), perSurahPlaying().ayah)
    }

    @Test
    fun skippingWhilePausedPlaysFromTheNewAyah() {
        perSurah.playFrom(raad, surah = 2, surahName = "Al-Baqara", ayah = 3, ayahCount = 286)
        perSurah.pause()

        perSurah.skipToNext()

        assertEquals(false, engine.paused)
        assertEquals(true, perSurahPlaying().isPlaying)
    }

    @Test
    fun skippingStopsAtBothEndsOfASurahPerFile() {
        perSurah.playFrom(raad, surah = 2, surahName = "Al-Baqara", ayah = 1, ayahCount = 286)
        assertEquals(false, perSurahPlaying().hasPrevious)
        perSurah.skipToPrevious()
        assertEquals(AyahRef(2, 1), perSurahPlaying().ayah)

        perSurah.playFrom(raad, surah = 2, surahName = "Al-Baqara", ayah = 286, ayahCount = 286)
        assertEquals(false, perSurahPlaying().hasNext)
        perSurah.skipToNext()
        assertEquals(AyahRef(2, 286), perSurahPlaying().ayah)
    }

    @Test
    fun aSurahWhoseTimesDoNotFitPlaysWholeFromTheStartAndMarksNothing() {
        // Surah 23 is one of the two surahs of this reciter without times.
        perSurah.playFrom(raad, surah = 23, surahName = "Al-Mu'minun", ayah = 50, ayahCount = 118)

        val state = perSurahPlaying()
        assertEquals(false, state.following)
        assertEquals(0L, engine.position)
        assertEquals(listOf("/audio/raad-kurdi-r1/023.mp3"), engine.files)
        assertEquals(false, state.hasNext)
        assertEquals(false, state.hasPrevious)
        engine.position = 600_000L
        perSurah.followPosition()
        perSurah.skipToNext()
        assertEquals(state, perSurahPlaying())
    }

    @Test
    fun onlyTheWholeRecordingThatOwnsTheClockCanSeekByTime() {
        perSurah.playFrom(raad, surah = 23, surahName = "Al-Mu'minun", ayah = 1, ayahCount = 118)
        val whole = perSurahPlaying()
        assertEquals(null, perSurah.recordingClock.read(whole))
        engine.duration = 90_000
        perSurah.pause()
        perSurah.recordingClock.seek(whole, 57_000)
        assertEquals(RecordingTime(57_000, 90_000), perSurah.recordingClock.read(whole))
        assertTrue(engine.paused)
        kotlin.test.assertFailsWith<IllegalArgumentException> { perSurah.recordingClock.seek(whole, 90_001) }
        perSurah.playFrom(raad, surah = 2, surahName = "Al-Baqara", ayah = 3, ayahCount = 286)
        assertEquals(null, perSurah.recordingClock.read(whole))
        kotlin.test.assertFailsWith<IllegalStateException> { perSurah.recordingClock.seek(whole, 0) }
        assertEquals(20_000L, engine.position)
    }

    @Test
    fun aSurahFileThatIsNotOnTheDeviceIsAProblem() {
        perSurah.playFrom(raad, surah = 3, surahName = "Al Imran", ayah = 1, ayahCount = 200)

        val problem = assertIs<PlayerState.Problem>(perSurah.state.value)
        assertEquals("The audio of Raad Al-Kurdi for 3:1 is not on this device yet", problem.message)
        assertTrue(engine.stopped)
    }

    @Test
    fun missingTimesNameTheMissingTimingData() {
        val controller = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(2), withoutTimesFile = setOf(2)))
        controller.playFrom(raad, surah = 2, surahName = "Al-Baqara", ayah = 1, ayahCount = 286)

        assertEquals("The ayah timings of Raad Al-Kurdi for Al-Baqara are not on this device yet", assertIs<PlayerState.Problem>(controller.state.value).message)
    }

    // The owner's choice (2026-12-03): times that cannot be read are said, and the surah is still heard, whole from its start with no ayah marked. A selection needs the times, so it fails.
    @Test
    fun damagedTimesSayWhatWentWrongAndTheSurahPlaysWhole() {
        val controller = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(2), badTimes = setOf(2)))
        controller.playFrom(raad, surah = 2, surahName = "Al-Baqara", ayah = 5, ayahCount = 286)

        val playing = assertIs<PlayerState.Playing>(controller.state.value)
        assertFalse(playing.following)
        assertEquals(AyahRef(2, 1), playing.ayah)
        assertEquals("The ayah times of Raad Al-Kurdi for Al-Baqara could not be read, so it plays whole. What went wrong: The times of surah 2 are damaged", playing.note)
        assertEquals(listOf(AudioItem("/audio/raad-kurdi-r1/002.mp3", "Al-Baqara", "Raad Al-Kurdi", raad.id, repeatableAyah = false)), engine.items)

        controller.playRange(raad, surah = 2, surahName = "Al-Baqara", first = 3, last = 5, ayahCount = 286)
        val problem = assertIs<PlayerState.Problem>(controller.state.value)
        assertEquals("The ayah times of Raad Al-Kurdi for Al-Baqara could not be read, so a selection cannot be played: The times of surah 2 are damaged", problem.message)
    }

    @Test
    fun aFailureInAFileOfOnePerSurahKeepsTheAyahItWasAt() {
        perSurah.playFrom(raad, surah = 2, surahName = "Al-Baqara", ayah = 3, ayahCount = 286)

        engine.fail(index = 0, reason = "decoder error")

        val problem = assertIs<PlayerState.Problem>(perSurah.state.value)
        assertEquals(AyahRef(2, 3), problem.ayah)
        assertEquals("Could not play 2:3: decoder error", problem.message)
    }

    @Test
    fun followingThePositionDoesNothingWithoutARecitationPerSurah() {
        perSurah.followPosition()
        assertEquals(PlayerState.Idle, perSurah.state.value)

        perSurah.playFrom(Reciters.Alafasy, surah = 1, surahName = "Al-Fatiha", ayah = 3, ayahCount = 7)
        engine.position = 999_000L
        perSurah.followPosition()
        assertEquals(AyahRef(1, 3), perSurahPlaying().ayah)
    }

    @Test
    fun skippingByTenSeeksToThatAyahAndStopsAtTheEnd() {
        perSurah.playFrom(raad, surah = 2, surahName = "Al-Baqara", ayah = 3, ayahCount = 286)

        perSurah.skipBy(10)
        assertEquals(120_000L, engine.position)
        assertEquals(AyahRef(2, 13), perSurahPlaying().ayah)

        perSurah.skipBy(1_000)
        assertEquals(AyahRef(2, 286), perSurahPlaying().ayah)
        assertEquals(2_850_000L, engine.position)
    }
}
