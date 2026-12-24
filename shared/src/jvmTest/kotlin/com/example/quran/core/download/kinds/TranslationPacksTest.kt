package com.example.quran.core.download.kinds

import kotlin.test.assertFalse
import com.example.quran.core.translations.updates.TranslationVersion
import com.example.quran.core.data.TanzilTextParser
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.newTestRoot
import com.example.quran.testing.AssetFiles
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toPath
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The catalog of the 115 Tanzil translations and a real install of three of them, served from our own copy of the files, so the bytes that
 * arrive are the ones the manifest records. Names, numbers and sizes are checked, never a piece of a translation. The catalog has no hash: the translations are Tanzil's.
 */
class TranslationPacksTest {
    private val catalog = File(System.getProperty("quran.assets.dir"), "Code/download_catalog.txt").readText()
    private val packs = TranslationPacks.parse(catalog).filter { it.provider == DataProvider.Tanzil }
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()

    @AfterTest
    fun cleanUp() {
        files.deleteRecursively(root, mustExist = false)
    }

    @Test
    fun theCatalogListsEveryTanzilTranslationWithItsSizeAndNoHash() {
        assertEquals(115, packs.size)
        assertEquals(packs.size, packs.map { it.id }.toSet().size)
        for (pack in packs) {
            val file = pack.files.single()
            assertEquals("https://tanzil.net/trans/${TranslationPacks.translationId(pack.id)}", file.url)
            assertTrue(file.bytes > 100_000, pack.id)
            assertNull(file.sha256, pack.id)
        }
        val sahih = packs.single { it.id == "translation:en.sahih" }
        assertEquals("Saheeh International", sahih.title)
        assertEquals("English", sahih.detail)
        assertEquals("Saheeh International", sahih.by)
    }

    @Test
    fun everyTranslationThatShipsIsListedSoDownloadsShowsItAsAPartOfTheApp() {
        val listed = TranslationPacks.parse(catalog).map { TranslationPacks.translationId(it.id) }
        val shipped = runBlocking { QuranRepository().bundledTranslations() }.map { it.id }
        assertEquals(emptyList(), shipped - listed.toSet())
    }

    @Test
    fun everySizeOfTheCatalogIsTheOneOfOurOwnFile() {
        for (pack in packs) {
            val file = pack.files.single()
            val ours = AssetFiles.file("Translations/Tanzil/${TranslationPacks.translationId(pack.id)}.txt")
            assertEquals(ours.length(), file.bytes, "${pack.id}: the size")
        }
    }

    @Test
    fun threeTranslationsInstallFromTheirOwnBytesAndAreReadBackAsTheParserReadsOurFiles() {
        val chosen = listOf("en.sahih", "de.aburida", "ur.jalandhry").map { id -> packs.single { it.id == "translation:$id" } }
        val served = chosen.associate { pack ->
            pack.files.single().url to AssetFiles.file("Translations/Tanzil/${TranslationPacks.translationId(pack.id)}.txt").readBytes()
        }.toMutableMap()
        val store = DownloadStore(root)
        val installer = PackInstaller(FakeFetcher(files, served), store, files)
        for (pack in chosen) {
            runBlocking { installer.install(pack) {} }
            assertTrue(store.isReady(pack), pack.id)
            val bytes = runBlocking { store.readVerified(pack, pack.files.single()) }
            val original = AssetFiles.file("Translations/Tanzil/${TranslationPacks.translationId(pack.id)}.txt").readBytes()
            assertTrue(bytes.contentEquals(original), "${pack.id} was not installed byte for byte")
            assertEquals(6236, TanzilTextParser.parse(bytes.decodeToString(throwOnInvalidSequence = true)).passages.ayahCount)
        }
        assertEquals("$root/Downloads/translations/en.sahih.txt".toPath(), store.pathOf(chosen[0].files.single()))
    }

    // Filipino counts its explanations on through the surah and is read aloud too: from the download to what the reader sees.
    @Test
    fun aTextOfQuranEncIsDownloadedAndReadWithItsVersionAndExplanations() = runBlocking {
        val pack = TranslationPacks.parse(catalog).single { it.id == "translation:tl.rwwad" }
        val bytes = AssetFiles.file("Translations/QuranEnc/tagalog_rwwad.csv").readBytes()
        assertEquals(bytes.size.toLong(), pack.files.single().bytes)
        val store = DownloadStore(root)
        PackInstaller(FakeFetcher(files, mutableMapOf(pack.files.single().url to bytes)), store, files).install(pack) {}
        assertEquals("1.1.4", TranslationVersion.held(store, pack))
        val repository = QuranRepository(store)
        val choice = repository.translationChoices().single { it.id == "tl.rwwad" }
        assertEquals("Filipino" to "1.1.4", choice.language to choice.version)
        val translation = repository.loadTranslation("tl.rwwad")
        assertEquals("Rowwad Translation Center, QuranEnc.com, version 1.1.4", translation.info.credit)
        assertEquals(choice.explanations, (1..114).sumOf { surah -> checkNotNull(translation.explanations).surah(surah).sumOf { it.size } })
    }

    @Test
    fun aVersionOfQuranEncIsComparedByItsNumbersAndNotByItsLetters() {
        assertTrue(TranslationVersion.isNewer("1.0.10", "1.0.9"))
        assertTrue(TranslationVersion.isNewer("1.1", "1.0.9"))
        assertFalse(TranslationVersion.isNewer("1.0.9", "1.0.9"))
        assertFalse(TranslationVersion.isNewer("1.0.9", "1.0.10"))
    }
}
