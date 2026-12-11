package com.example.quran.core.audio.timing.qud

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.quran.core.audio.AudioShape
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.TimesSource
import com.example.quran.core.audio.engine.FolderAudioLibrary
import com.example.quran.core.audio.timing.BadTimesFile
import com.example.quran.core.audio.timing.WordAt
import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.policy.DownloadPolicy
import com.example.quran.core.download.policy.DownloadSettingsStore
import com.example.quran.core.download.sha256
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.model.AyahRef
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.ZERO

/**
 * 8/10: the times of most voices come through here, and a wrong one marks the wrong ayah. Every file is made up in this test: none of QUD's data may be in the repository.
 */
class QudTimesStoreTest {
    private val place = "https://audio.test/reader"
    private val voice = QudVoice("some_reader", sha256(place.encodeToByteArray()), notTaken = (4..114).toSet() + 2, faulty = setOf(2))
    private val rows = """["1:1",4000,7000,true,0],["1:2",7000,9000,false,0],["1:2",9000,12000,true,0],["2:1",0,900,true,0],["3:1",100,200,true,0],["3:3",300,400,true,0]"""

    // The same rows with their words. In 1:1 the reciter goes back and says both words again; the second 1:2 is a repeat that is not canonical.
    private val wordRows = """["1:1",4000,7000,true,0,[[1,4000,5000],[2,5000,6000],[1,6000,6500],[2,6500,7000]]],["1:2",7000,9000,false,null,[[1,7000,9000]]],""" +
        """["1:2",9000,12000,true,0,[[1,9000,10000],[2,10500,12000]]],["2:1",0,900,true,0,[[1,0,900]]],["3:1",100,200,true,0,[[1,100,200]]],["3:3",300,400,true,0,[[1,300,400]]]"""

    @Test
    fun theTimesAreFetchedOnceKeptAndReadAgainOffline() = fixture { scope ->
        val store = store(scope)
        assertNull(store.prepared(voice))
        store.prepare(voice)
        val times = checkNotNull(store.prepared(voice)).timesOf(1, 2)
        assertEquals(listOf(4000L, 9000L), times.startsMillis, "Of a repeated ayah the canonical row is taken")
        assertEquals(listOf(7000L, 12000L), times.endsMillis)
        fetcher.beforeAnswer = { throw DownloadFailure.NoConnection() }
        val later = store(scope)
        later.prepare(voice)
        assertEquals(times, checkNotNull(later.prepared(voice)).timesOf(1, 2))
        assertEquals(1, fetcher.requests.size)
    }

    @Test
    fun aSurahThatIsNotWholeOrIsForAnotherRecordingIsRefusedByItsReason() = fixture { scope ->
        val store = store(scope)
        store.prepare(voice)
        val found = checkNotNull(store.prepared(voice))
        assertTrue("every ayah once" in assertFailsWith<BadTimesFile> { found.timesOf(3, 3) }.message.orEmpty())
        assertFailsWith<BadTimesFile>("the surah has more ayat than the times") { found.timesOf(1, 7) }
        assertFailsWith<BadTimesFile>("a surah that is not taken") { found.timesOf(2, 1) }
        val moved = voice.copy(recitation = "moved_reader", addresses = sha256("https://elsewhere.test".encodeToByteArray()))
        served[moved.url] = zip("moved_reader")
        store.prepare(moved)
        assertTrue("another recording" in assertFailsWith<BadTimesFile> { checkNotNull(store.prepared(moved)).timesOf(1, 2) }.message.orEmpty())
    }

    @Test
    fun anAyahLeftOutIsFilledBetweenItsNeighboursOnlyWhereItWasHeard() = fixture { scope ->
        val store = store(scope)
        // 3:2 has no row: heard, it runs from the end of 3:1 to the start of 3:3; not heard, the surah stays refused (above).
        val heard = voice.copy(heard = setOf(AyahRef(3, 2)))
        store.prepare(heard)
        val times = checkNotNull(store.prepared(heard)).timesOf(3, 3)
        assertEquals(listOf(100L, 200L, 300L), times.startsMillis)
        assertEquals(listOf(200L, 300L, 400L), times.endsMillis)
        // When a later release of QUD lists a heard ayah after all, its own row is taken and nothing is filled.
        val listed = voice.copy(heard = setOf(AyahRef(1, 2)))
        store.prepare(listed)
        assertEquals(listOf(4000L, 9000L), checkNotNull(store.prepared(listed)).timesOf(1, 2).startsMillis)
    }

    @Test
    fun eachWordIsLitFromItsStartUntilTheNextWordAndAnAyahWithoutWordTimesHasNone() = fixture { scope ->
        val store = store(scope)
        val heard = voice.copy(heard = setOf(AyahRef(3, 2)))
        store.prepare(heard)
        val words = checkNotNull(checkNotNull(store.prepared(heard)).timesOf(1, 2).words)
        assertNull(words.at(3000), "Nothing before the first word")
        assertEquals(WordAt(1, 1, 2), words.at(4500))
        assertEquals(WordAt(1, 1, 2), words.at(6200), "A word said again is lit again")
        assertNull(words.at(7500), "The repeat that is not canonical lights nothing, as it marks no ayah")
        assertEquals(WordAt(2, 1, 2), words.at(10200), "A short breath keeps the word lit until the next one starts")
        assertEquals(WordAt(2, 2, 2), words.at(11000))
        assertNull(words.at(12500), "The light goes out at the end of the ayah")
        assertEquals(0, checkNotNull(store.prepared(heard)).timesOf(3, 3).words?.countIn(2), "A filled ayah has no word times")
    }

    @Test
    fun whatIsNotQudsFileIsNeverKept() = fixture { scope ->
        val store = store(scope)
        for (wrong in listOf("<html>".encodeToByteArray(), zip("another_reader"))) {
            served[voice.url] = wrong
            assertFailsWith<DownloadFailure.ChangedAtSource> { store.prepare(voice) }
            assertNull(store.prepared(voice))
            assertFalse(FileSystem.SYSTEM.listRecursively(root).any { it.name.startsWith(voice.recitation) })
        }
    }

    @Test
    fun aFaultOfTheServerIsAskedThreeTimesAndAMissingFileOnce() = fixture { scope ->
        var answers = 0
        fetcher.beforeAnswer = { if (++answers < 3) throw DownloadFailure.ServerSaid(500) }
        val told = mutableListOf<String>()
        store(scope).prepare(voice) { told += it.words }
        assertEquals(3, answers)
        assertEquals(listOf("Trying again · 2 of 3", "Trying again · 3 of 3"), told, "The listener is told each time")
        fetcher.beforeAnswer = { throw DownloadFailure.ServerSaid(500) }
        val before = fetcher.requests.size
        assertFailsWith<DownloadFailure.ServerSaid> { store(scope).prepare(voice.copy(recitation = "never_served")) }
        assertEquals(3, fetcher.requests.size - before)
        fetcher.beforeAnswer = {}
        assertFailsWith<DownloadFailure.ServerSaid> { store(scope).prepare(voice.copy(recitation = "missing")) }
        assertEquals(4, fetcher.requests.size - before)
    }

    @Test
    fun aVoiceAsksQudOnlyForTheSurahsItTakesFromIt() = fixture { scope ->
        val reciter = Reciters.RaadAlKurdi.copy(shape = AudioShape.PerSurah(withoutTimes = setOf(2), qud = voice))
        assertEquals(listOf(TimesSource.Qud, TimesSource.None, TimesSource.Qud, TimesSource.Published), (1..4).map(reciter::timesFrom))
        assertEquals(listOf(false, true, false), (1..3).map(reciter::faultReported))
        val store = store(scope)
        val library = QudAudioLibrary(FolderAudioLibrary("$root/Audio"), store)
        assertFalse(library.needsPreparation(reciter, 4, 176))
        assertTrue(library.needsPreparation(reciter, 1, 2))
        library.prepare(reciter, 1, 2) {}
        assertFalse(library.needsPreparation(reciter, 1, 2))
        assertEquals(2, library.timesOf(reciter, 1, 2)?.ayahCount)
        assertNull(library.timesOf(reciter, 4, 176))
    }

    private fun zip(slug: String): ByteArray {
        val addresses = (1..114).joinToString(",") { "\"$it\":\"$place/${it.toString().padStart(3, '0')}.mp3\"" }
        val times = """{"_meta":{"schema_version":3,"slug":"$slug","units":"ms","riwayah":"hafs"},"rows":[$rows]}"""
        val words = """{"_meta":{"schema_version":3,"slug":"$slug","units":"ms","riwayah":"hafs","tier":"word","layout":"rows=[[ref,start,end,canonical,silence_after,words],...]"},"rows":[$wordRows]}"""
        fun packed(text: String) = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(text.encodeToByteArray()) } }.toByteArray()
        return ByteArrayOutputStream().also { out ->
            ZipOutputStream(out).use { zip ->
                for ((name, bytes) in listOf("catalog.json" to """{"audio":{"chapter_urls":{$addresses}}}""".encodeToByteArray(), "verse_timestamps.json.gz" to packed(times), "word_timestamps.json.gz" to packed(words))) {
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(bytes)
                }
            }
        }.toByteArray()
    }

    private inner class Fixture {
        val root = newTestRoot()
        val served = mutableMapOf(voice.url to zip(voice.recitation))
        val fetcher = FakeFetcher(FileSystem.SYSTEM, served)
        private var settings = 0

        suspend fun store(scope: CoroutineScope): QudTimesStore {
            val saved = DownloadSettingsStore(PreferenceDataStoreFactory.create(scope = scope) { File(root.toString(), "policy${settings++}.preferences_pb") })
            return QudTimesStore(root.toString(), fetcher, waits = listOf(ZERO, ZERO)).also { it.configure(DownloadPolicy(saved, null, scope).also { policy -> policy.load() }) }
        }
    }

    private fun fixture(block: suspend Fixture.(CoroutineScope) -> Unit) = runBlocking {
        val fixture = Fixture()
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        try {
            fixture.block(scope)
        } finally {
            scope.coroutineContext[Job]!!.cancelAndJoin()
            FileSystem.SYSTEM.deleteRecursively(fixture.root)
        }
    }
}
