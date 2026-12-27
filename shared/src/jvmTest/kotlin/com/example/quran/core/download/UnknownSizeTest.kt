package com.example.quran.core.download

import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.ContentCheck
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.download.transfer.DownloadFailure
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * A provider that makes the file on request (Tanzil's Quran text) gives no length that stays the same, so the catalog's size is only a guess and the
 * pack's own content check is the only judge of what arrives (First run: Project_Manag/Docs/First_Run). These tests fix that contract: any length is
 * taken when the check passes, a failing check places nothing, a cut file is never continued, and the receipt keeps the size that was installed.
 */
class UnknownSizeTest {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val store = DownloadStore(root)
    private val content = ByteArray(4000) { (it % 97).toByte() }
    private val served = mutableMapOf("https://files.test/u.txt" to content)
    private val guess = 1000L
    private val seen = mutableListOf<List<Pair<String, Int>>>()

    private fun pack(check: ContentCheck = ContentCheck { seen += it.map { file -> file.path to file.bytes.size } }) = DownloadPack(
        id = "test:unknown", kind = AssetKind.Translation, titleWords = { "Unknown size" }, detailWords = { "Test" }, provider = DataProvider.Tanzil,
        license = License.TanzilTranslation,
        files = listOf(PackFile("https://files.test/u.txt", "Downloads/test/u.txt", null, guess, sizeIsHint = true)),
        check = check,
    )

    @AfterTest
    fun cleanUp() {
        files.deleteRecursively(root, mustExist = false)
    }

    private fun install(pack: DownloadPack, fetcher: FakeFetcher = FakeFetcher(files, served), progress: (InstallProgress) -> Unit = {}) =
        runBlocking { PackInstaller(fetcher, store, files) { null }.install(pack, progress) }

    @Test
    fun aFileIsInstalledWhateverItsLengthWhenTheCheckPassesAndTheReceiptKeepsTheRealSize() {
        val pack = pack()
        install(pack)
        assertTrue(store.isReady(pack))
        assertEquals(listOf(listOf("Downloads/test/u.txt" to content.size)), seen, "the check saw the file under the place it is going to")
        assertContentEquals(content, runBlocking { store.readVerified(pack, pack.files.single()) })
        assertTrue(files.read(store.markerOf(pack)) { readUtf8() }.contains("|-|${content.size}\n"), "the receipt names the size that was installed")
        // A new start reads the receipt from the disk, and a catalog that guesses another size is still the same pack.
        assertTrue(DownloadStore(root).isReady(pack))
        val guessedAgain = DownloadPack(
            pack.id, pack.kind, { pack.title }, { pack.detail }, pack.provider, pack.license,
            listOf(PackFile("https://files.test/u.txt", "Downloads/test/u.txt", null, guess * 2, sizeIsHint = true)), check = pack.check,
        )
        assertTrue(DownloadStore(root).isReady(guessedAgain))
    }

    @Test
    fun aFailingCheckPlacesNothingAndSaysWhy() {
        val pack = pack(ContentCheck { throw DownloadFailure.ChangedAtSource("u.txt", "line 7 has no ayah number") })
        val failure = assertFailsWith<DownloadFailure.ChangedAtSource> { install(pack) }
        assertEquals("line 7 has no ayah number", failure.why)
        assertTrue("line 7 has no ayah number" in failure.message.orEmpty())
        assertFalse(store.isReady(pack))
        assertFalse(files.exists(root / "Downloads/test/u.txt"))
        assertFalse(store.hasClaim(pack), "a retry starts from a clean staging folder, it would fetch the same bad file otherwise")
        assertFalse(files.exists(store.stagingOf(pack)))
    }

    @Test
    fun aCutFileIsFetchedWholeAgainNeverContinued() {
        val pack = pack()
        val fetcher = FakeFetcher(files, served).also { it.cutAfter = 1500 }
        assertFailsWith<DownloadFailure.NoConnection> { install(pack, fetcher) }
        install(pack, fetcher)
        assertEquals(listOf(0L, 0L), fetcher.requests.map { it.resumeFrom }, "no range was asked for a file of unknown size")
        assertTrue(fetcher.requests.all { it.sizeIsHint })
        assertTrue(store.isReady(pack))
        assertContentEquals(content, runBlocking { store.readVerified(pack, pack.files.single()) })
    }

    @Test
    fun aFileThatChangedOnThePhoneSinceItWasInstalledIsNotReadyAndNotRead() {
        val pack = pack()
        install(pack)
        files.write(root / "Downloads/test/u.txt") { write(content, 0, content.size - 10) }
        assertFalse(store.isReady(pack))
        assertFailsWith<DownloadFailure.ChangedAtSource> { runBlocking { store.readVerified(pack, pack.files.single()) } }
    }

    @Test
    fun theBarNeverRunsPastItsEndWhenTheFileIsBiggerThanTheGuess() {
        val progress = mutableListOf<InstallProgress.Fetching>()
        install(pack()) { (it as? InstallProgress.Fetching)?.let(progress::add) }
        assertTrue(progress.isNotEmpty() && progress.all { it.done <= it.total }, "done never passes total: $progress")
        assertEquals(content.size.toLong(), progress.last().done)
    }

    @Test
    fun aPackWithAFileOfUnknownSizeMustCarryACheckAndNoHash() {
        val file = PackFile("https://files.test/u.txt", "Downloads/test/u.txt", null, guess, sizeIsHint = true)
        assertFailsWith<IllegalArgumentException> {
            DownloadPack("test:no-check", AssetKind.Translation, { "x" }, { "x" }, DataProvider.Tanzil, License.TanzilTranslation, listOf(file))
        }
        assertFailsWith<IllegalArgumentException> { PackFile("https://files.test/u.txt", "Downloads/test/u.txt", "a".repeat(64), guess, sizeIsHint = true) }
    }
}
