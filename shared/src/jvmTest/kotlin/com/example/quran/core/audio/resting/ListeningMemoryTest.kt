package com.example.quran.core.audio.resting

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.quran.core.audio.PlaySpan
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.SpanPart
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.model.AyahRef
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

/** The place of the recitation from one visit to the next. Benefit 7: when it breaks, a listener loses the place in a long surah without a word, and only after the app was closed. */
class ListeningMemoryTest {
    private val store = ListeningStore(PreferenceDataStoreFactory.create(produceFile = { File.createTempFile("listening", ".preferences_pb").apply { delete(); deleteOnExit() } }))
    private val engine = FakeAudioEngine()
    private val reciter = Reciters.Sudais

    /** A player of a new process over the same file. */
    private fun player() = PlaybackController(engine, FakeAudioLibrary(setOf(1, 2, 3)), CoroutineScope(Dispatchers.Unconfined), memory = ListeningMemory(store))

    // The file is written beside the player, so a check waits for it.
    private suspend fun holds(place: ListeningPlace?) = withTimeout(5_000) { while (store.load() != place) delay(5) }

    @Test
    fun theAyahThatIsHeardIsKeptAndIsGoneWhenThePlayerIsClosed() = runBlocking {
        val player = player()
        player.playFrom(reciter, 2, "Al-Baqara", 243, 286)
        holds(ListeningPlace(AyahRef(2, 243)))
        player.skipToNext()
        player.pause()
        holds(ListeningPlace(AyahRef(2, 244)))

        assertEquals(ListeningPlace(AyahRef(2, 244)), player().memory!!.recall(), "a new process finds it")

        player.stop()
        holds(null)
    }

    @Test
    fun aHearingOfAVoiceLeavesThePlaceAlone() = runBlocking {
        val player = player()
        player.playFrom(reciter, 2, "Al-Baqara", 243, 286)
        holds(ListeningPlace(AyahRef(2, 243)))
        player.playSample(reciter, 1, "Al-Fatiha", 7)
        player.stop()
        delay(100)
        assertEquals(ListeningPlace(AyahRef(2, 243)), store.load())
    }

    @Test
    fun aJuzWaitsAsAJuzAndGoesOnFromItsAyah() = runBlocking {
        val span = PlaySpan("Juz 3", listOf(SpanPart(2, 253..286, "Al-Baqara", 286), SpanPart(3, 1..92, "Aal-i-Imraan", 200)))
        val first = player()
        first.playSpan(reciter, span, part = 1, startAt = 10)
        holds(ListeningPlace(AyahRef(3, 10), ListeningRun(AyahRef(2, 253), AyahRef(3, 92), "Juz 3")))
        engine.stop()

        val next = player()
        next.rest(PlayerState.Resting(reciter, AyahRef(3, 10), 200, "Aal-i-Imraan", 1..92, span))
        assertEquals(emptyList(), engine.items, "nothing is loaded before Play")
        next.toggle()

        val playing = assertIs<PlayerState.Playing>(next.state.value)
        assertEquals(AyahRef(3, 10), playing.ayah)
        assertEquals("Juz 3", playing.span?.span?.title)
    }

    @Test
    fun whatIsWrittenIsReadAndBrokenDataStops() {
        for (place in listOf(ListeningPlace(AyahRef(2, 243)), ListeningPlace(AyahRef(2, 5), ListeningRun(AyahRef(2, 1), AyahRef(2, 9))), ListeningPlace(AyahRef(3, 1), ListeningRun(AyahRef(2, 253), AyahRef(3, 92), "Juz 3")))) {
            assertEquals(place, ListeningPlace.parse(place.write()))
        }
        assertFailsWith<IllegalStateException> { ListeningPlace.parse("2:5\t2:9") }
    }
}
