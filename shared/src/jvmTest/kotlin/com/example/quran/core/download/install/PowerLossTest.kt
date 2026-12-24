package com.example.quran.core.download.install

import com.example.quran.core.audio.faces.ReciterFaceFiles
import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.testPack
import com.example.quran.core.translations.list.TranslationListFiles
import kotlinx.coroutines.runBlocking
import okio.FileHandle
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.Path
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Benefit 10/10: a phone that went off in the middle of a download kept the names of its files and lost their content, and the app then stopped at every start (seen on the emulator, 2026-12-24). */
class PowerLossTest {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val content = byteArrayOf(1, 2, 3)
    private val pack = testPack("file.bin" to content)
    private val fetcher = FakeFetcher(files, mutableMapOf(pack.files.single().url to content))

    @AfterTest
    fun cleanUp() = files.deleteRecursively(root, mustExist = false)

    private fun install(store: DownloadStore) = runBlocking { PackInstaller(fetcher, store, files).install(pack) {} }

    private fun lose(path: Path, left: String = "") {
        assertTrue(files.exists(path), "nothing to lose: $path")
        files.write(path) { writeUtf8(left) }
    }

    @Test
    fun aReceiptAndItsFileWithoutContentAreNoDownloadAndOneTapBringsThemBack() {
        val before = DownloadStore(root).also(::install)
        for (left in listOf("", "\u0000\u0000\u0000", "file.bin|cut")) {
            lose(before.markerOf(pack), left)
            lose(before.pathOf(pack.files.single()))
            val after = DownloadStore(root)
            assertFalse(after.isReady(pack))
            install(after)
            assertTrue(DownloadStore(root).isReady(pack))
            assertContentEquals(content, runBlocking { after.readVerified(pack, pack.files.single()) })
        }
    }

    @Test
    fun aClaimWithoutContentDoesNotStopTheStartAndTheDownloadGoesOn() {
        val before = DownloadStore(root)
        runBlocking { before.claim(pack) }
        lose(before.stagingOf(pack) / "files.claim")
        val after = DownloadStore(root)
        assertFalse(after.hasClaim(pack))
        install(after)
        assertTrue(after.isReady(pack))
    }

    @Test
    fun aQueueOfZerosIsNoQueueAndAnEmptyOneStaysAsItIs() {
        val store = DownloadStore(root)
        store.saveQueue(listOf("test:first"))
        lose(root / "Downloads/queue.txt", "\u0000\u0000")
        assertEquals(emptyList(), store.savedQueue())
        store.saveQueue(emptyList())
        assertEquals(emptyList(), store.savedQueue())
        assertTrue(files.exists(root / "Downloads/queue.txt"))
    }

    @Test
    fun theListsOfTheServerWithoutContentAreAskedForAgain() = runBlocking {
        val store = DownloadStore(root)
        val shipped = "release|1\ntranslation|en.probe|English|Probe|Nobody|July 30, 2012|3|https://tanzil.net/trans/en.probe\n"
        val translations = TranslationListFiles(store)
        translations.setLookedOn(20_000)
        assertEquals(20_000L, translations.lookedOn())
        val lists = root / "Downloads/lists"
        files.write(lists / "translations_v2.txt") { writeUtf8("") }
        lose(lists / "translations_v2.day")
        assertEquals(1, translations.newest(shipped).release)
        assertNull(translations.lookedOn())

        val faces = ReciterFaceFiles(store)
        files.createDirectories(faces.arriving.parent!!)
        for (name in listOf("manifest.json", "manifest.next.json")) files.write(faces.arriving.parent!! / name) { writeUtf8("") }
        faces.applyNext()
        assertNull(faces.current())
    }

    /** Whole but wrong content is not a power loss: it stays a hard error. */
    @Test
    fun aReceiptThatIsWholeButWrongStillStops() {
        val store = DownloadStore(root).also(::install)
        lose(store.markerOf(pack), "file.bin|no hash|3\n")
        assertFailsWith<IllegalStateException> { DownloadStore(root) }
    }

    @Test
    fun aReceiptIsOnTheDiskBeforeItGetsItsName() {
        val steps = mutableListOf<String>()
        val watched = object : ForwardingFileSystem(files) {
            override fun openReadWrite(file: Path, mustCreate: Boolean, mustExist: Boolean): FileHandle {
                steps += "on disk ${file.name}"
                return super.openReadWrite(file, mustCreate, mustExist)
            }
            override fun atomicMove(source: Path, target: Path) {
                steps += "named ${target.name}"
                super.atomicMove(source, target)
            }
        }
        watched.writeAtomically(root / "ready/a.ok", "line\n")
        assertEquals(listOf("on disk a.ok.tmp", "named a.ok"), steps)
    }
}
