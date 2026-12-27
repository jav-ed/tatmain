package com.example.quran.core.download

import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A file that another provider serves has no hash in the catalog (Quran_Resources, `Project_Manag/Docs/Decisions/hash_Policy.md`): it can change at
 * the source without telling us, so it is held by its size only. These tests fix that contract: what is checked, what is not, and that the receipt
 * of such a pack reads back.
 */
class HeldBySizeTest {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val store = DownloadStore(root)
    private val content = ByteArray(4000) { (it % 97).toByte() }
    private val served = mutableMapOf("https://files.test/t.txt" to content)
    private val pack = DownloadPack(
        id = "test:by-size", kind = AssetKind.Translation, titleWords = { "Held by size" }, detailWords = { "Test" }, provider = DataProvider.Tanzil,
        license = License.TanzilTranslation,
        files = listOf(PackFile("https://files.test/t.txt", "Downloads/test/t.txt", null, content.size.toLong())),
    )

    @AfterTest
    fun cleanUp() {
        files.deleteRecursively(root, mustExist = false)
    }

    private fun install() = runBlocking { PackInstaller(FakeFetcher(files, served), store, files) { null }.install(pack) {} }

    @Test
    fun aFileWithoutAHashIsInstalledWhenItsSizeMatchesAndTheReceiptReadsBack() {
        install()
        assertTrue(store.isReady(pack))
        assertContentEquals(content, runBlocking { store.readVerified(pack, pack.files.single()) })
        // A new start reads the receipt from the disk: the dash that stands for the missing hash must be understood.
        assertTrue(DownloadStore(root).isReady(pack))
    }

    @Test
    fun aFileOfAnotherSizeIsRefusedAndNothingIsPlaced() {
        served["https://files.test/t.txt"] = content.copyOf(content.size - 1)
        assertFailsWith<DownloadFailure.ChangedAtSource> { install() }
        assertFalse(store.isReady(pack))
        assertFalse(files.exists(root / "Downloads/test/t.txt"))
    }

    @Test
    fun otherBytesOfTheSameSizeAreInstalledBecauseOnlyThePacksOwnCheckLooksAtContent() {
        served["https://files.test/t.txt"] = content.copyOf().also { it[7] = (it[7] + 1).toByte() }
        install()
        assertTrue(store.isReady(pack))
    }

    @Test
    fun aFileCutOnThePhoneIsNotReadAndTheReaderGetsToDownloadItAgain() {
        install()
        files.write(root / "Downloads/test/t.txt") { write(content, 0, content.size - 10) }
        assertFailsWith<DownloadFailure.ChangedAtSource> { runBlocking { store.readVerified(pack, pack.files.single()) } }
        assertFalse(store.isReady(pack))
    }

    @Test
    fun aHashIsEitherAbsentOrExactlySixtyFourCharacters() {
        assertNull(PackFile("https://files.test/x", "x", null, 1).sha256)
        assertEquals("a".repeat(64), PackFile("https://files.test/x", "x", "a".repeat(64), 1).sha256)
        assertFailsWith<IllegalArgumentException> { PackFile("https://files.test/x", "x", "abc", 1) }
    }
}
