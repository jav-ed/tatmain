package com.example.quran.core.audio

import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * A passage heard on the second player beside the recitation (Project_Manag/Docs/Dua/Redesign/listening_To_A_Dua.md): the recitation waits and comes back only when this player paused it, one voice
 * is heard at a time, and a whole run of passages plays one after the other. Two fake engines stand for the two players; the passages are only numbers of surahs and ayat.
 */
class SecondPlayerTest {
    private val recitationEngine = FakeAudioEngine()
    private val ownEngine = FakeAudioEngine()
    private val recitation = PlaybackController(recitationEngine, FakeAudioLibrary(surahs = setOf(1, 2)))

    // The second library has no recording of surah 18, which shows a recording that is missing.
    private val own = PlaybackController(ownEngine, FakeAudioLibrary(surahs = setOf(1, 2)))

    // Unconfined: a state of a controller reaches the second player at once, in the same step, so the tests need no clock.
    private val second = SecondPlayer(recitation, own, CoroutineScope(Dispatchers.Unconfined))
    private val voice = Reciters.Alafasy
    private val surahs = SurahLookup { SurahSummary("Surah $it", 286) }
    private val passages = listOf(SavedPassage(AyahRef(2, 5), AyahRef(2, 6)), SavedPassage(AyahRef(2, 8)), SavedPassage(AyahRef(1, 6), AyahRef(1, 7)), SavedPassage(AyahRef(18, 10)))

    private fun recite() = recitation.playFrom(voice, surah = 2, surahName = "Al-Baqara", ayah = 1, ayahCount = 286)

    private fun listen(from: Int, andOn: Boolean = false) = second.listen(voice, passages, from, andOn, surahs)

    private fun heardFiles() = ownEngine.files.map { it.substringAfterLast('/') }

    private fun hearing() = assertIs<SecondState.Hearing>(second.state.value)

    private fun recitationPlaying() = assertIs<PlayerState.Playing>(recitation.state.value)

    @Test
    fun aPassageIsHeardOnTheSecondPlayerWhileTheRecitationWaitsWhereItWas() {
        recite()
        listen(from = 0)

        assertEquals(listOf("002005.mp3", "002006.mp3"), heardFiles())
        assertEquals(SecondState.Hearing(item = 0, ayah = AyahRef(2, 5), isPlaying = true, isBuffering = false), second.state.value)
        // The recitation is as it was, in the same surah at the same ayah, and only paused.
        assertTrue(recitationEngine.paused)
        assertFalse(recitationPlaying().isPlaying)
        assertEquals(AyahRef(2, 1), recitationPlaying().ayah)
    }

    @Test
    fun theRecitationIsTakenUpAgainWhenThePassageHasEnded() {
        recite()
        listen(from = 0)
        ownEngine.finish()

        assertEquals(SecondState.Silent, second.state.value)
        assertFalse(recitationEngine.paused)
        assertTrue(recitationPlaying().isPlaying)
    }

    @Test
    fun aRecitationThatTheReaderHadPausedStaysPaused() {
        recite()
        recitation.pause()
        listen(from = 0)
        ownEngine.finish()

        assertEquals(SecondState.Silent, second.state.value)
        assertTrue(recitationEngine.paused)
        assertFalse(recitationPlaying().isPlaying)
    }

    @Test
    fun withNoRecitationNothingIsStartedOrPaused() {
        listen(from = 0)
        ownEngine.finish()

        assertEquals(PlayerState.Idle, recitation.state.value)
        assertTrue(recitationEngine.items.isEmpty())
    }

    @Test
    fun stoppingTheSecondPlayerTakesTheRecitationUpAgain() {
        recite()
        listen(from = 0)
        second.stop()

        assertEquals(SecondState.Silent, second.state.value)
        assertTrue(ownEngine.stopped)
        assertFalse(recitationEngine.paused)
        assertTrue(recitationPlaying().isPlaying)
    }

    @Test
    fun aSecondTapKeepsTheFactThatTheRecitationWasPlaying() {
        recite()
        listen(from = 0)
        // The recitation is paused now, by the second player: a tap on another passage must not read that as the reader's own pause.
        listen(from = 1)

        assertEquals(listOf("002008.mp3"), heardFiles())
        assertEquals(1, hearing().item)
        ownEngine.finish()
        assertFalse(recitationEngine.paused)
    }

    @Test
    fun aWholeRunPlaysPassageAfterPassageAndTheRecitationWaitsForTheLast() {
        recite()
        listen(from = 0, andOn = true)
        assertEquals(0, hearing().item)

        ownEngine.finish()
        assertEquals(listOf("002008.mp3"), heardFiles())
        assertEquals(1, hearing().item)
        assertTrue(recitationEngine.paused)

        ownEngine.finish()
        assertEquals(listOf("001006.mp3", "001007.mp3"), heardFiles())
        assertEquals(2, hearing().item)

        // The fourth passage has no recording on the second player's device: the run stops there with the reason, and the recitation comes back.
        ownEngine.finish()
        val problem = assertIs<SecondState.Problem>(second.state.value)
        assertEquals(3, problem.item)
        assertTrue(problem.message.contains("not on this device"), problem.message)
        assertFalse(recitationEngine.paused)
    }

    @Test
    fun aRecitationStartedByHandWhileAPassageIsHeardWinsAndIsLeftAlone() {
        recite()
        listen(from = 0)
        // The reader presses play on the bar.
        recitation.resume()

        assertEquals(SecondState.Silent, second.state.value)
        assertTrue(ownEngine.stopped)
        assertFalse(recitationEngine.paused)
        assertTrue(recitationPlaying().isPlaying)
    }

    @Test
    fun aMissingRecordingIsShownAgainOnEveryTapAndTheRecitationComesBack() {
        recite()
        listen(from = 3)

        val problem = assertIs<SecondState.Problem>(second.state.value)
        assertEquals(3, problem.item)
        assertTrue(problem.message.contains("not on this device"), problem.message)
        assertFalse(recitationEngine.paused)

        // The same message again is still shown, and the recitation does not stay paused behind it.
        listen(from = 3)
        assertIs<SecondState.Problem>(second.state.value)
        assertFalse(recitationEngine.paused)

        second.stop()
        assertEquals(SecondState.Silent, second.state.value)
    }

    @Test
    fun aVoiceThatCannotStartAtAnAyahIsRefusedWithTheReason() {
        val whole = Reciters.RaadAlKurdi.copy(shape = AudioShape.PerSurah(withoutTimes = setOf(2)))

        val refused = assertFailsWith<IllegalArgumentException> { second.listen(whole, passages, 0, andOn = false, surahs) }

        assertTrue(refused.message!!.contains("cannot start surah 2 at an ayah"), refused.message)
        assertEquals(SecondState.Silent, second.state.value)
        assertTrue(ownEngine.items.isEmpty())
    }

    @Test
    fun theReadersSpeedAndRepeatsAreUsedForThePassage() {
        recitation.setMode(PlayMode(speed = PlaybackSpeed.Slow, repeatEach = RepeatTimes.Twice))
        listen(from = 0)

        assertEquals(0.75f, ownEngine.playbackSpeed)
        assertEquals(2, ownEngine.repeatTimes)
    }

    @Test
    fun pausingThePassageLeavesTheRecitationPausedUntilThePassageStops() {
        recite()
        listen(from = 0)
        second.pause()

        assertFalse(hearing().isPlaying)
        assertTrue(recitationEngine.paused)

        second.resume()
        assertTrue(hearing().isPlaying)
    }
}
