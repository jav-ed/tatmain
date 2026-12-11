package com.example.quran.core.download.install

import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.testPack
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.FileFetcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The install in stages: what arrives is held against the hash, a stop keeps what arrived, nothing half-installed is ever left. */
class PackInstallerTest {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val store = DownloadStore(root)
    private val first = ByteArray(5000) { (it % 251).toByte() }
    private val second = ByteArray(3000) { (it % 13).toByte() }
    private val served = mutableMapOf("https://files.test/a.txt" to first, "https://files.test/b.txt" to second)
    private val fetcher = FakeFetcher(files, served)
    private val pack = testPack("a.txt" to first, "b.txt" to second)

    @AfterTest
    fun cleanUp() {
        files.deleteRecursively(root, mustExist = false)
    }

    private fun installer(free: Long? = null, with: FileFetcher = fetcher) = PackInstaller(with, store, files) { free }

    private fun install(with: PackInstaller = installer()) = runBlocking { with.install(pack) {} }

    @Test
    fun aPackIsFetchedCheckedPlacedAndMarkedReady() {
        val seen = mutableListOf<InstallProgress>()
        runBlocking { installer().install(pack) { seen += it } }
        assertTrue(store.isReady(pack))
        assertContentEquals(first, files.read(root / "Downloads/test/a.txt") { readByteArray() })
        assertContentEquals(second, files.read(root / "Downloads/test/b.txt") { readByteArray() })
        // The stages come in order, and the staging folder is gone.
        assertEquals(InstallProgress.Starting, seen.first())
        assertEquals(InstallProgress.Placing, seen.last())
        assertTrue(seen.indexOfFirst { it is InstallProgress.Checking } > seen.indexOfLast { it is InstallProgress.Fetching })
        assertFalse(files.exists(store.stagingOf(pack)))
        assertEquals(InstallProgress.Fetching(8000, 8000, 2, 2), seen.last { it is InstallProgress.Fetching })
    }

    @Test
    fun otherBytesThanTheCatalogNamesAreNeverInstalled() {
        val changed = first.copyOf().also { it[10] = (it[10] + 1).toByte() }
        served["https://files.test/a.txt"] = changed
        val failure = assertFailsWith<DownloadFailure.ChangedAtSource> { install() }
        assertEquals("a.txt", failure.fileName)
        assertFalse(store.isReady(pack))
        assertFalse(files.exists(root / "Downloads/test/a.txt"))
        assertFalse(files.exists(store.stagingOf(pack)))
    }

    @Test
    fun aFileOfAnotherSizeIsRefusedWithoutEvenCheckingItsHash() {
        served["https://files.test/b.txt"] = second + 1
        assertFailsWith<DownloadFailure.ChangedAtSource> { install() }
        assertFalse(store.isReady(pack))
        assertFalse(files.exists(root / "Downloads/test/a.txt"))
    }

    @Test
    fun aCutConnectionKeepsWhatArrivedAndTheNextTryContinuesFromThatByte() {
        fetcher.cutAfter = 2000
        assertFailsWith<DownloadFailure.NoConnection> { install() }
        assertFalse(store.isReady(pack))
        assertEquals(2000, store.keptBytes(pack))

        install()
        assertTrue(store.isReady(pack))
        // The second request for the first file asked for the rest from byte 2000, with the validator the server gave.
        val retry = fetcher.requests[1]
        assertEquals(2000, retry.resumeFrom)
        assertEquals("\"validator-of-https://files.test/a.txt\"", retry.ifRange)
        assertContentEquals(first, files.read(root / "Downloads/test/a.txt") { readByteArray() })
    }

    @Test
    fun aServerThatSendsAllAgainStillEndsInTheRightFile() {
        val noRanges = FakeFetcher(files, served, supportsRanges = false)
        noRanges.cutAfter = 2000
        assertFailsWith<DownloadFailure.NoConnection> { install(installer(with = noRanges)) }
        install(installer(with = noRanges))
        assertTrue(store.isReady(pack))
        assertContentEquals(first, files.read(root / "Downloads/test/a.txt") { readByteArray() })
    }

    @Test
    fun finishedFilesAreNotFetchedAgainAfterAStop() {
        served.remove("https://files.test/b.txt")
        assertFailsWith<DownloadFailure.ServerSaid> { install() }
        served["https://files.test/b.txt"] = second
        fetcher.requests.clear()
        install()
        assertEquals(listOf("https://files.test/b.txt"), fetcher.requests.map { it.url })
        assertTrue(store.isReady(pack))
    }

    @Test
    fun cancelKeepsTheStagingSoThePackCanContinue() {
        fetcher.beforeAnswer = { url -> if (url.endsWith("b.txt")) throw CancellationException("the reader paused it") }
        assertFailsWith<CancellationException> { install() }
        assertFalse(store.isReady(pack))
        assertEquals(5000, store.keptBytes(pack))
    }

    @Test
    fun withoutRoomNothingIsStarted() {
        val failure = assertFailsWith<DownloadFailure.NoRoom> { install(installer(free = 1000)) }
        assertEquals(8800, failure.neededBytes)
        assertTrue(fetcher.requests.isEmpty())
        assertFalse(files.exists(root / "Downloads/test/a.txt"))
    }

    @Test
    fun aStopInTheMiddleOfPlacingIsFinishedByTheNextTry() {
        install()
        // Take the pack back to the state of a crash between the two moves: the marker and the second file are gone, the first stays in place.
        files.delete(store.markerOf(pack))
        files.delete(root / "Downloads/test/b.txt")
        fetcher.requests.clear()
        install()
        assertTrue(store.isReady(pack))
        // The file that was in place was checked before, it is taken back and checked again, not fetched again.
        assertEquals(listOf("https://files.test/b.txt"), fetcher.requests.map { it.url })
    }

    /** Benefit 8/10: closing after the last received byte must not trigger an unsatisfiable range or require downloading that whole file again. */
    @Test
    fun aCompletePartialFileIsVerifiedWithoutAnotherRequest() {
        val staging = store.stagingOf(pack)
        files.createDirectories(staging)
        files.write(staging / "0.part") { write(first) }
        install()
        assertTrue(store.isReady(pack))
        assertEquals(listOf("https://files.test/b.txt"), fetcher.requests.map { it.url })
    }

    @Test
    fun removingAPackTakesEverythingOfItOffThePhone() {
        install()
        runBlocking { store.remove(pack) }
        assertFalse(store.isReady(pack))
        assertFalse(files.exists(root / "Downloads/test/a.txt"))
        assertFalse(files.exists(store.stagingOf(pack)))
    }

    @Test
    fun aFileThatChangedOnThePhoneIsNotReadAndTheReaderGetsToDownloadItAgain() {
        install()
        files.write(root / "Downloads/test/a.txt") { writeUtf8("not what was installed") }
        assertFailsWith<DownloadFailure.ChangedAtSource> { runBlocking { store.readVerified(pack, pack.files[0]) } }
        assertFalse(store.isReady(pack))
    }
}
