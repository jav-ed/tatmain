package com.example.quran.core.download

import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.data.TanzilTextParser
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.kinds.QuranTextCheck
import com.example.quran.core.download.kinds.ReadingPacks
import com.example.quran.core.download.model.StagedFile
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.testing.AssetFiles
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
 * The reading pack and its final checks (First run: Project_Manag/Docs/First_Run). The pack is installed from the real held files through the real installer; the failing cases are
 * made from those same bytes at test time by cutting, removing or breaking structure, never by typing or changing a letter of the text. Nothing here reads the network.
 */
class ReadingPackTest {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val store = DownloadStore(root)
    private val metadata = TanzilMetadataParser.parse(AssetFiles.text("Text/Tanzil/quran-data.xml"))
    private val arabic = AssetFiles.file("Text/Tanzil/quran-uthmani.txt").readBytes()
    private val search = AssetFiles.file("Text/Tanzil/quran-simple-clean.txt").readBytes()
    private val check = QuranTextCheck(metadata)

    @AfterTest
    fun cleanUp() {
        files.deleteRecursively(root, mustExist = false)
    }

    private fun catalog() = "reading|${ReadingPacks.ARABIC_FILE}|${arabic.size}|https://files.test/arabic\nreading|${ReadingPacks.SEARCH_FILE}|${search.size}|https://files.test/search\n"
    private fun install(served: Map<String, ByteArray>) =
        runBlocking { PackInstaller(FakeFetcher(files, served.toMutableMap()), store, files) { null }.install(ReadingPacks.parse(catalog(), metadata)) {} }

    private fun lines(bytes: ByteArray) = bytes.decodeToString().split('\n')
    private fun verify(bytes: ByteArray) = check.verify(listOf(StagedFile("Downloads/quran/${ReadingPacks.ARABIC_FILE}", bytes)))
    private fun failureOf(bytes: ByteArray) = assertFailsWith<DownloadFailure.ChangedAtSource> { verify(bytes) }

    @Test
    fun theHeldFilesPassTheChecksAndInstallThroughTheRealInstaller() {
        val served = mapOf("https://files.test/arabic" to arabic, "https://files.test/search" to search)
        install(served)
        val pack = ReadingPacks.parse(catalog(), metadata)
        assertTrue(store.isReady(pack))
        assertContentEquals(arabic, runBlocking { store.readVerified(pack, ReadingPacks.fileOf(pack, ReadingPacks.ARABIC_FILE)) })
        assertContentEquals(search, runBlocking { store.readVerified(pack, ReadingPacks.fileOf(pack, ReadingPacks.SEARCH_FILE)) })
        val read = TanzilTextParser.parse(arabic.decodeToString()).passages
        assertEquals(6236, (1..114).sumOf { read.surah(it).size })
    }

    @Test
    fun aTextCutShortIsRefusedAndNothingIsPlaced() {
        val served = mapOf("https://files.test/arabic" to arabic.copyOf(arabic.size / 2), "https://files.test/search" to search)
        val failure = assertFailsWith<DownloadFailure.ChangedAtSource> { install(served) }
        assertEquals(ReadingPacks.ARABIC_FILE, failure.fileName)
        assertFalse(store.isReady(ReadingPacks.parse(catalog(), metadata)))
        assertFalse(files.exists(root / "Downloads/quran"), "nothing of the pack is placed when one file fails")
    }

    @Test
    fun bytesThatAreNotUtf8AreRefused() {
        assertTrue("UTF-8" in failureOf(arabic + byteArrayOf(0xFF.toByte(), 0xFE.toByte())).why.orEmpty())
    }

    @Test
    fun aLineThatLosesItsBarIsRefusedWithItsLineNumber() {
        val broken = lines(arabic).toMutableList().also { it[4] = it[4].replaceFirst('|', 'x') }
        assertTrue("Line 5" in failureOf(broken.joinToString("\n").encodeToByteArray()).why.orEmpty())
    }

    @Test
    fun aMissingAyahIsRefusedBecauseTheTablesSayHowManyThereAre() {
        val data = lines(arabic).filter { it.isNotEmpty() && !it.startsWith("#") }
        val withoutLast = (data.dropLast(1) + lines(arabic).filter { it.startsWith("#") }).joinToString("\n")
        assertTrue("surah 114 has 5 ayat" in failureOf(withoutLast.encodeToByteArray()).why.orEmpty())
    }

    @Test
    fun aTextWithoutTheNoticeOfTanzilIsRefused() {
        val withoutNotice = lines(arabic).filter { it.isNotEmpty() && !it.startsWith("#") }.joinToString("\n")
        assertTrue("notice" in failureOf(withoutNotice.encodeToByteArray()).why.orEmpty())
    }

    @Test
    fun carriageReturnsAndEmptyAyahsAreRefused() {
        assertTrue("carriage return" in failureOf(arabic.decodeToString().replace("\n", "\r\n").encodeToByteArray()).why.orEmpty())
        val empty = lines(arabic).toMutableList().also { it[0] = "1|1|" }
        assertTrue("has no text" in failureOf(empty.joinToString("\n").encodeToByteArray()).why.orEmpty())
    }

    @Test
    fun theCatalogOfThePackNamesExactlyTheTwoFilesInOrder() {
        assertFailsWith<IllegalArgumentException> { ReadingPacks.parse("reading|${ReadingPacks.ARABIC_FILE}|1|https://files.test/a\n", metadata) }
        assertFailsWith<IllegalArgumentException> { ReadingPacks.parse("reading|${ReadingPacks.SEARCH_FILE}|1|https://files.test/a\nreading|${ReadingPacks.ARABIC_FILE}|1|https://files.test/b\n", metadata) }
        assertTrue(ReadingPacks.parse(catalog(), metadata).files.all { it.sizeIsHint && it.sha256 == null })
    }
}
