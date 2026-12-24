package com.example.quran.core.translations

import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.model.AyahRef
import com.example.quran.core.translations.list.TranslationList
import com.example.quran.core.translations.list.TranslationListFiles
import com.example.quran.core.translations.updates.TranslationUpdates
import com.example.quran.core.translations.updates.TranslationVersion
import com.example.quran.core.updates.Update
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.delay
import com.example.quran.core.updates.Updates
import com.example.quran.core.settings.createSettingsStore
import kotlinx.coroutines.withTimeout
import okio.FileSystem
import java.io.File
import java.util.concurrent.Executors
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A reader never loses the translation they read because our list names a newer one: it stays, the newer one waits, and only a whole and checked file takes its place. The files here are made up and
 * hold no translation. The list itself is the one the app ships.
 */
class TranslationUpdatesTest {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val store = DownloadStore(root)
    private val url = "https://tanzil.net/trans/en.probe"
    private val old = text("July 30, 2012", "probe")
    private val new = text("December 1, 2026", "a longer probe")
    private val served = mutableMapOf(url to old)
    private val fetcher = FakeFetcher(files, served)
    private val main = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + main)
    private val before = list(1, "July 30, 2012", old)
    private val after = list(2, "December 1, 2026", new)

    private fun text(version: String, words: String) = "1|1|$words\n\n#  Last Update: $version\n".encodeToByteArray()

    private fun list(release: Int, version: String, file: ByteArray) = TranslationList.parse(
        "release|$release\ntranslation|en.probe|English|Probe|Nobody|$version|${file.size}|$url\n" +
            "mistake|en.probe|July 30, 2012|other|26:50-26:75|-1\nmistake|en.probe|July 30, 2012|cut|2:140|\n",
    )

    @AfterTest
    fun cleanUp() {
        runBlocking { scope.coroutineContext[Job]!!.cancelAndJoin() }
        main.close()
        files.deleteRecursively(root, mustExist = false)
    }

    private val id = before.packs.single().id

    /** An app started with [list], on a phone that already holds the old text. */
    private fun started(list: TranslationList): DownloadCenter {
        runBlocking { PackInstaller(fetcher, store, files).install(before.packs.single()) {} }
        return DownloadCenter(list.packs, PackInstaller(fetcher, store, files), store, scope)
    }

    private fun held() = files.read(store.pathOf(before.packs.single().files.single())) { readByteArray() }

    private fun TranslationUpdates.await(matches: (List<Update>) -> Boolean) = runBlocking { withTimeout(10_000) { waiting.first(matches) } }

    @Test
    fun theHeldTextStaysInTheChoicesWhenTheListNamesAnotherSizeAndTheNewOneWaits() {
        val center = started(after)
        assertEquals(PackState.Ready, center.stateOf(id))
        assertTrue(id in runBlocking { withTimeout(10_000) { center.availableIds(AssetKind.Translation).first() } })
        val update = TranslationUpdates(after, center, store, scope).await { it.isNotEmpty() }.single()
        assertEquals("English · Probe", update.name)
        assertEquals("2:140 and 26:50 to 26:75 are corrected.", update.change)
        assertEquals("Tanzil", update.publisher.substringBefore(' '))
    }

    @Test
    fun nothingWaitsForTheVersionThatIsHeld() {
        val updates = TranslationUpdates(before, started(before), store, scope)
        assertEquals(emptyList(), updates.waiting.value)
        assertEquals("July 30, 2012", TranslationVersion.held(store, before.packs.single()))
    }

    @Test
    fun theNewVersionTakesThePlaceOfTheOldOneAndNothingWaitsAnymore() {
        val center = started(after)
        val updates = TranslationUpdates(after, center, store, scope)
        updates.await { it.isNotEmpty() }
        served[url] = new
        runBlocking(main) { center.update(id) }
        updates.await { it.isEmpty() }
        assertTrue(new.contentEquals(held()))
        // The text is in place a moment before the download says that it is done.
        runBlocking { withTimeout(10_000) { center.states.first { it.getValue(id) == PackState.Ready } } }
    }

    @Test
    fun anUpdateThatDoesNotArriveWholeSaysSoAndLeavesTheHeldTextInUse() {
        val center = started(after)
        // The address still gives the old bytes, which are not those the list names.
        runBlocking(main) { center.update(id) }
        val state = runBlocking { withTimeout(10_000) { center.states.first { it.getValue(id) is PackState.Failed }.getValue(id) } }
        assertIs<PackState.Failed>(state)
        assertTrue(old.contentEquals(held()))
        assertTrue(store.isReady(after.packs.single()))
        assertTrue(id in runBlocking { withTimeout(10_000) { center.availableIds(AssetKind.Translation).first() } })
    }

    @Test
    fun aClosedOfferStaysClosedAfterAStartStillWaitsInDownloadsAndTheNextVersionIsOfferedAnew() {
        val center = started(after)
        val closed = createSettingsStore((root / "settings.preferences_pb").toString()).closedUpdates
        fun start(list: TranslationList) = Updates(listOf(TranslationUpdates(list, center, store, scope)), scope, closed) {}
        fun Updates.await(what: Updates.() -> StateFlow<List<Update>>) = runBlocking { withTimeout(10_000) { what().first { it.isNotEmpty() }.single() } }
        val first = start(after)
        // Waited for here and closed there: the answer comes on that same one thread.
        val offer = first.await { offered }
        runBlocking(main) { first.close(offer) }
        runBlocking { withTimeout(10_000) { while (closed.load().isEmpty()) delay(20) } }

        val again = start(after)
        assertEquals("December 1, 2026", again.await { waiting }.version)
        runBlocking { delay(300) }
        assertEquals(emptyList(), again.offered.value)
        // The same thing in its next version is another key, so what was closed says nothing about it.
        assertTrue(again.waiting.value.single().copy(version = "January 1, 2027").key !in runBlocking { closed.load() })
    }

    @Test
    fun aListWithNewerReleaseIsUsedFromTheNextStartAndOneThatLacksATextIsNot() {
        val kept = TranslationListFiles(store)
        fun shippedText() = "release|1\ntranslation|en.probe|English|Probe|Nobody|July 30, 2012|${old.size}|$url\n"
        fun arrive(text: String) {
            files.createDirectories(kept.arriving.parent!!)
            files.write(kept.arriving) { writeUtf8(text) }
            kept.keepArrived(TranslationList.parse(shippedText()))
        }
        arrive(shippedText().replace("release|1", "release|2").replace("en.probe", "en.other"))
        assertEquals(1, kept.newest(shippedText()).release)
        arrive("release|3")
        assertEquals(1, kept.newest(shippedText()).release)
        arrive(shippedText().replace("release|1", "release|4"))
        assertEquals(4, kept.newest(shippedText()).release)
        // An app that ships a newer one still has no use for the kept one.
        assertEquals(5, kept.newest(shippedText().replace("release|1", "release|5")).release)
        assertEquals(1, kept.newest(shippedText()).release)
    }

    @Test
    fun theShippedListIsReadWholeAndEachVersionOfItsMistakesIsTheOneTheListNames() {
        val list = TranslationList.parse(File(System.getProperty("quran.assets.dir"), "Code/Translations/app_list.txt").readText())
        assertEquals(list.idsWithMistakes, list.currentMistakes.keys.map { it.id }.toSet(), "a known mistake of a version nobody can hold")
        list.packs.filter { it.provider.displayName.startsWith("Tanzil") }.forEach { TranslationVersion.day(assertNotNull(it.version)) }
        val sarwar = list.mistakesIn("en.sarwar", "July 30, 2012")
        assertEquals(26, sarwar.ayahCount)
        assertEquals(AyahRef(26, 49), sarwar.at(AyahRef(26, 50))?.shownAt(AyahRef(26, 50)))
        assertNull(sarwar.at(AyahRef(26, 49)))
        assertNull(list.mistakesIn("en.sarwar", "December 1, 2026").at(AyahRef(26, 50)))
    }
}
