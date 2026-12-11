package com.example.quran.core.audio

import com.example.quran.core.audio.engine.AudioLibrary
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.audio.streaming.StreamCatalogue
import com.example.quran.core.audio.streaming.StreamSource
import com.example.quran.core.audio.streaming.StreamTimings
import com.example.quran.core.audio.streaming.StreamingAudioLibrary
import com.example.quran.core.audio.timing.AyahTimes
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FetchResult
import com.example.quran.core.download.transfer.FileFetcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Whether a recitation is on the device decides nothing about where it starts (owner's question of 2026-11-04, after "Listen from here" began Al-Baqara of Ahmad Al Nufais at its start
 * while another surah of his played from its ayah). A recording that streams starts at the time of the ayah exactly as an installed one, once its times are there; only a recording
 * whose times do not fit plays whole, installed or not ([Reciter.startsAtAyah]). Why a surah plays whole, and how many do: Project_Manag/Docs/Assets/Reciters/known_Issues.md ("A surah that plays whole").
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StreamedStartTest {
    private val raad = Reciters.RaadAlKurdi

    @Test
    fun aSurahThatIsNotOnTheDeviceStartsAtTheTimeOfTheAyahAfterItsTimesCame() = runTest {
        val engine = FakeAudioEngine()
        val controller = PlaybackController(engine, StreamedLibrary(), this)

        controller.playFrom(raad, surah = 2, surahName = "Al-Baqara", ayah = 3, ayahCount = 286)
        runCurrent()

        val state = assertIs<PlayerState.Playing>(controller.state.value)
        assertEquals(20_000L, engine.position)
        assertTrue(state.following)
        assertEquals("https://cdn.mp3quran.net/audio/raad-kurdi-r1/002.mp3", engine.items.single().stream?.url)
    }

    @Test
    fun aStreamedSurahWhoseTimesDoNotFitPlaysWholeFromTheStartLikeAnInstalledOne() = runTest {
        val engine = FakeAudioEngine()
        val controller = PlaybackController(engine, StreamedLibrary(), this)

        // Surah 23 is one of the two surahs of this reciter without times.
        controller.playFrom(raad, surah = 23, surahName = "Al-Mu'minun", ayah = 50, ayahCount = 118)
        runCurrent()

        val state = assertIs<PlayerState.Playing>(controller.state.value)
        assertFalse(state.following)
        assertEquals(0L, engine.position)
        assertEquals("https://cdn.mp3quran.net/audio/raad-kurdi-r1/023.mp3", engine.items.single().stream?.url)
    }

    @Test
    fun theStreamingLibraryFetchesTimesOnlyForASurahThatCanStartAtAnAyah() {
        val catalogue = StreamCatalogue()
        catalogue.register(listOf(pack(2, 23)))
        val library = StreamingAudioLibrary(FakeAudioLibrary(surahs = emptySet()), catalogue, StreamTimings("/never-used", NoFetches))

        assertTrue(library.needsPreparation(raad, 2, 286), "The times of a surah that can start at an ayah come before the sound")
        assertFalse(library.needsPreparation(raad, 23, 118), "A surah without usable times has nothing to fetch")
        assertEquals("https://cdn.mp3quran.net/audio/raad-kurdi-r1/023.mp3", library.surahStreamOf(raad, 23)?.url)
        assertNull(library.surahFileOf(raad, 2))
    }

    /** Nothing is on the device: every recording streams from its pinned address, and the times of a surah come with its preparation, as the provider-backed library does it. */
    private class StreamedLibrary : AudioLibrary by FakeAudioLibrary(surahs = emptySet()) {
        private val prepared = mutableSetOf<Int>()
        override fun needsPreparation(reciter: Reciter, surah: Int, ayahCount: Int) = surah !in prepared
        override suspend fun prepare(reciter: Reciter, surah: Int, ayahCount: Int, onRetry: (com.example.quran.core.download.transfer.Retry) -> Unit) { prepared += surah }
        override fun surahStreamOf(reciter: Reciter, surah: Int) = StreamSource("https://cdn.mp3quran.net/audio/${reciter.folder}/${reciter.surahFileName(surah)}", null, 1_000_000)
        override fun timesOf(reciter: Reciter, surah: Int, ayahCount: Int) =
            if (surah in prepared) AyahTimes(List(ayahCount) { it * 10_000L }, List(ayahCount) { it * 10_000L + 9_000L }) else null
    }

    private object NoFetches : FileFetcher {
        override suspend fun fetch(request: FetchRequest): FetchResult = error("This test must not fetch: ${request.url}")
    }

    private fun pack(vararg surahs: Int) = DownloadPack("recitation:example:1", AssetKind.Recitation, "Example", "Example", raad.source.provider, License.MP3Quran,
        surahs.map { PackFile("https://cdn.mp3quran.net/audio/raad-kurdi-r1/${name(it)}", "Audio/raad-kurdi-r1/${name(it)}", "a".repeat(64), 1_000_000) })

    private fun name(surah: Int) = "${surah.toString().padStart(3, '0')}.mp3"
}
