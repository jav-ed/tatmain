package com.example.quran.core.audio.spoken

import com.example.quran.core.audio.PlayMode
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.RepeatTimes
import com.example.quran.core.audio.engine.AudioClip
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.audio.queue.NO_TURNS
import com.example.quran.core.audio.streaming.StreamSource
import com.example.quran.core.model.AyahRef
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A wrong order here would put a translation under the wrong ayah, so the turns are checked item by item. */
@OptIn(ExperimentalCoroutinesApi::class)
class TranslationTurnsTest {
    private val engine = FakeAudioEngine()
    private val german = TranslationVoices.German

    // Every ayah is a part of one file, two seconds long, except the absent ones.
    private inner class Readings(private val absent: Set<Int>) : SpokenLibrary {
        override fun isReady(voice: TranslationVoice) = true
        override suspend fun prepare(voice: TranslationVoice) = error("Already there")
        override fun placeOf(voice: TranslationVoice, ref: AyahRef): SpokenPlace? = if (ref.ayah in absent) null
        else SpokenPlace(StreamSource("https://d1.islamhouse.com/${ref.surah}.mp3", null, 1_000), AudioClip(ref.ayah * 2_000L, ref.ayah * 2_000L + 1_500), path = "Spoken/de/${ref.surah}.mp3")
    }

    private fun controller(absent: Set<Int> = emptySet()) = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2, 100)), spoken = Readings(absent))
    private fun PlaybackController.playing() = state.value as PlayerState.Playing
    private fun both(repeat: RepeatTimes = RepeatTimes.Once) = PlayMode(heard = Heard(translation = german), repeatEach = repeat)
    private val heardNow get() = engine.items.map { if (it.stream == null) it.file.substringAfterLast('/') else "de ${it.clip!!.startMillis / 2_000}" }

    @Test
    fun theTranslationFollowsEachAyahAndTheBismillahStaysBeforeTheFirst() {
        val player = controller().apply { setMode(both()) }
        player.playRange(Reciters.Husary, 2, "Al-Baqara", 1, 3, 286)

        assertEquals(listOf("001001.mp3", "002001.mp3", "de 1", "002002.mp3", "de 2", "002003.mp3", "de 3"), heardNow)
        engine.listener!!.onItem(2)
        assertEquals(1, player.playing().ayah.ayah)
        assertTrue(player.playing().translating)
        // The next ayah begins with its recitation, also from inside a translation.
        player.skipToNext()
        assertEquals(3, engine.index)
        assertFalse(player.playing().translating)
        player.skipToPrevious()
        assertEquals(0, engine.index)
    }

    @Test
    fun aSurahInOneFileIsCutIntoItsAyatAndOnlyTheRecitationRepeats() {
        val player = controller().apply { setMode(both(RepeatTimes.ThreeTimes)) }
        player.playFrom(Reciters.RaadAlKurdi, 1, "Al-Faatiha", 2, 7)

        assertEquals(2, engine.index)
        assertEquals(10_000, engine.position)
        assertEquals(14, engine.items.size)
        assertEquals(AudioClip(10_000, 19_000), engine.items[2].clip)
        assertEquals("de 2", heardNow[3])
        assertEquals(listOf(true, false), engine.items.slice(2..3).map { it.repeatableAyah })
    }

    @Test
    fun aReadingOnThePhoneIsPlayedFromThereAndNotAskedFromTheInternet() {
        val here = object : SpokenLibrary by Readings(emptySet()) {
            override fun placeOf(voice: TranslationVoice, ref: AyahRef) = Readings(emptySet()).placeOf(voice, ref)?.let { if (ref.ayah == 1) it.copy(onPhone = "/phone/${it.path}") else it }
        }
        val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1)), spoken = here).apply { setMode(both()) }
        player.playRange(Reciters.Husary, 1, "Al-Faatiha", 1, 2, 7)

        val (kept, streamed) = engine.items.filter { it.voice == german.id }
        assertEquals("/phone/Spoken/de/1.mp3" to null, kept.file to kept.stream)
        assertEquals(AudioClip(2_000, 3_500), kept.clip)
        assertEquals("https://d1.islamhouse.com/1.mp3", streamed.stream?.url)
    }

    @Test
    fun whereNothingIsStreamedAnAyahThatIsNotHereIsRecitedAndToldApartFromOneTheReadingLacks() {
        val here = object : SpokenLibrary by Readings(setOf(3)) {
            override val streams = false
            override fun placeOf(voice: TranslationVoice, ref: AyahRef) = Readings(setOf(3)).placeOf(voice, ref)?.let { if (ref.surah == 1 && ref.ayah == 1) it.copy(onPhone = "/phone/${it.path}") else it }
        }
        val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 100)), spoken = here).apply { setMode(both()) }
        player.playRange(Reciters.Husary, 1, "Al-Faatiha", 1, 3, 7)

        assertEquals(listOf("/phone/Spoken/de/1.mp3"), engine.items.filter { it.voice == german.id }.map { it.file })
        assertTrue(engine.items.all { it.stream == null })
        assertEquals("The German of ayah 2 is not on this phone yet, so it is only recited. Download it to hear it. This reading does not have ayah 3, so it is only recited.", player.playing().said)

        player.setMode(PlayMode(heard = Heard(recitation = false, translation = german)))
        player.playFrom(Reciters.Husary, 100, "Al-Aadiyaat", 1, 11)
        assertEquals("The German of Al-Aadiyaat is not on this phone yet. Download it to hear it.", (player.state.value as PlayerState.Problem).message)
    }

    @Test
    fun changingWhatIsHeardKeepsTheAyahAndThePause() {
        val player = controller()
        player.playFrom(Reciters.RaadAlKurdi, 1, "Al-Faatiha", 1, 7)
        engine.position = 45_000
        player.pause()

        player.setMode(both())
        assertEquals(5, player.playing().ayah.ayah)
        assertTrue(engine.paused)
        player.setMode(PlayMode(heard = Heard(recitation = false, translation = german)))
        assertEquals(listOf("de 1", "de 2", "de 3", "de 4", "de 5", "de 6", "de 7"), heardNow)
        assertEquals(4, engine.index)
        assertEquals(german.title, player.playing().voiceName)
        player.setMode(PlayMode())
        assertEquals(1, engine.items.size)
        assertEquals(40_000, engine.position)
    }

    @Test
    fun aRecordingWithoutAyahMarksPlaysOnAndSaysWhy() {
        val player = controller()
        player.playFrom(Reciters.RaadAlKurdi, 100, "Al-Aadiyaat", 1, 11)
        engine.position = 30_000

        player.setMode(both())
        assertEquals(30_000, engine.position)
        assertEquals(NO_TURNS, player.playing().note)
        player.setMode(PlayMode())
        assertNull(player.playing().note)
    }

    @Test
    fun ayatTheReadingDoesNotHaveAreOnlyRecitedOrLeftOut() {
        val player = controller(absent = setOf(3, 4)).apply { setMode(both()) }
        player.playRange(Reciters.Husary, 1, "Al-Faatiha", 2, 5, 7)
        assertEquals(listOf("001002.mp3", "de 2", "001003.mp3", "001004.mp3", "001005.mp3", "de 5"), heardNow)
        assertEquals("This reading does not have ayat 3 to 4, so they are only recited.", player.playing().note)

        player.setMode(PlayMode(heard = Heard(recitation = false, translation = german)))
        assertEquals(listOf("de 2", "de 5"), heardNow)
        // From an ayah that is not there the next one that is there plays.
        player.goToAyah(4)
        assertEquals(1, engine.index)
        assertEquals(5, player.playing().ayah.ayah)
    }

    // The engine reports a file that is gone while the recitation before it still plays; nothing may stop for it, and the note names it.
    @Test
    fun aTranslationGoneFromItsSourceIsSaidAndTheListeningGoesOnUntilNothingIsThere() {
        val player = controller(absent = setOf(3)).apply { setMode(both()) }
        player.playRange(Reciters.Husary, 1, "Al-Faatiha", 2, 5, 7)
        assertTrue(engine.listener!!.onNotAtSource(1))
        assertFalse(engine.listener!!.onNotAtSource(0), "A missing recitation is a failure as before")
        assertEquals("This reading does not have ayah 3, so it is only recited. The translation of ayah 2 could not be found at its source, so it is only recited.", player.playing().said)

        player.setMode(PlayMode(heard = Heard(recitation = false, translation = german)))
        assertEquals(listOf(true, true, false), (0..2).map { engine.listener!!.onNotAtSource(it) })
        assertEquals("This reading does not have ayah 3, so it is left out. The translation of ayat 2, 4 could not be found at its source, so they are left out.", player.playing().said)
    }

    // On the phone the first choice of a language stopped the sound and closed the sheet while the list was read (2026-12-22).
    @Test
    fun whatPlaysGoesOnUntilTheVoiceIsReadyAndAChoiceTakenBackChangesNothing() = runTest {
        val gate = CompletableDeferred<Unit>()
        var ready = false
        val slow = object : SpokenLibrary by Readings(emptySet()) {
            override fun isReady(voice: TranslationVoice) = ready
            override suspend fun prepare(voice: TranslationVoice) { gate.await(); ready = true }
        }
        val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2)), this, spoken = slow)
        player.playFrom(Reciters.Husary, 1, "Al-Faatiha", 1, 7)
        player.setMode(both())
        runCurrent()
        assertEquals(7, engine.items.size)
        assertTrue(player.playing().isPlaying)

        player.setMode(PlayMode())
        player.setMode(both())
        gate.complete(Unit)
        runCurrent()
        assertEquals(14, engine.items.size)
        player.stop()
    }
}
