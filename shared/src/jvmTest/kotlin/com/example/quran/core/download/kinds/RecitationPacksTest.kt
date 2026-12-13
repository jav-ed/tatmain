package com.example.quran.core.download.kinds

import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.engine.FolderAudioLibrary
import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.addresses
import com.example.quran.core.download.model.thanks
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.model.AyahRef
import com.example.quran.testing.AssetFiles
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The list of the recitations a reader can download, read against the real files we hold: the sizes of all of them (the list has no hash: the recordings are the providers'), and a real install of one
 * surah served from our own copy, so the bytes that arrive are the ones the audio manifest records. Names, numbers and bytes are checked, never a recitation heard.
 */
class RecitationPacksTest {
    private val assets = File(System.getProperty("quran.assets.dir"))
    private val catalog = File(System.getProperty("quran.assets.dir"), "Code/download_catalog_recitations.txt").readText()
    private val metadata = TanzilMetadataParser.parse(File(assets, "Text/Tanzil/quran-data.xml").readText())
    private val alafasy = RecitationPacks.packsOf(catalog, Reciters.Alafasy, metadata) { "Surah ${metadata.surah(it).transliteratedName}" }
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()

    @AfterTest
    fun cleanUp() {
        files.deleteRecursively(root, mustExist = false)
    }

    @Test
    fun theListHoldsTheEightOfferedWholeRecitationsOfTheIslamicNetworkAndNotTheOnesOfMp3QuranNorTheOneThatIsNotOffered() {
        // In the order of their folders.
        assertEquals(
            // Maher Al-Muaiqly left the list on 2026-12-02: his voice is MP3Quran's set 102 now. Husary Mujawwad and Jibreel joined on 2026-12-03.
            // Alafasy keeps his block in the list we hold and is not offered since 2026-12-11 (Reciters.isWithdrawn), so he is not named here.
            listOf("ar.abdurrahmaansudais", "ar.ahmedajamy", "ar.hudhaify", "ar.husary", "ar.husarymujawwad", "ar.muhammadjibreel", "ar.saoodshuraym", "ar.shaatree"),
            RecitationPacks.reciterIds(catalog),
        )
        assertEquals(
            listOf(Reciters.Sudais, Reciters.Ajamy, Reciters.Hudhaify, Reciters.Husary, Reciters.HusaryMujawwad, Reciters.Jibreel, Reciters.Shuraim, Reciters.Shaatree),
            RecitationPacks.downloadable(catalog),
        )
        assertTrue(Reciters.RaadAlKurdi !in RecitationPacks.downloadable(catalog))
        assertTrue(RecitationPacks.packsByReciter(catalog, metadata) { "x" }.none { Reciters.isWithdrawn(it.first.id) })
    }

    @Test
    fun anAddressOfAHostTheAppDoesNotThankIsBrokenDataAndStopsTheApp() {
        // A file with its own address (the fourth field) must lie at a provider the app thanks. Sudais's block is the first, so his 001001 is the line changed.
        val strange = catalog.replaceFirst(Regex("(?m)^001001\\|1\\|(\\d+)$"), "001001|1|$1|https://example.org/001001.mp3")
        assertTrue(assertFailsWith<IllegalStateException> { RecitationPacks.packsOf(strange, Reciters.Sudais, metadata) { "x" } }.message!!.contains("example.org"))
    }

    @Test
    fun aReciterHasOnePackForEverySurahWithAnAyahFileForEveryAyah() {
        assertEquals(114, alafasy.size)
        assertEquals(6236, alafasy.flatMap { it.files }.distinctBy { it.path }.size)
        assertEquals(metadata.surahs.map { it.ayahCount + if (it.number != 1 && it.number != 9) 1 else 0 }, alafasy.map { it.files.size })
        // Benefit 9/10: deleting an overlapping group must not remove a surah's required playback dependency.
        for (pack in alafasy.filterIndexed { index, _ -> index != 0 && index != 8 }) assertSame(alafasy[0].files[0], pack.files[0])
        assertEquals("recitation:ar.alafasy:1", alafasy.first().id)
        assertEquals("recitation:ar.alafasy:114", alafasy.last().id)
        for (pack in alafasy) {
            assertEquals(AssetKind.Recitation, pack.kind)
            assertEquals(DataProvider.IslamicNetwork, pack.provider)
            assertEquals("Mishary Alafasy", pack.detail)
            assertEquals(listOf("Islamic Network", "Mishary Alafasy"), pack.thanked)
        }
        // The number in the address is the place of the ayah in the whole Quran, as the source counts it.
        assertEquals("https://cdn.islamic.network/quran/audio/64/ar.alafasy/1.mp3", alafasy.first().files.first().url)
        assertEquals("https://cdn.islamic.network/quran/audio/64/ar.alafasy/6236.mp3", alafasy.last().files.last().url)
        assertEquals("Audio/ar.alafasy-64kbps/002255.mp3", alafasy[1].files[255].path)
        assertEquals("https://cdn.islamic.network/quran/audio/64/ar.alafasy/262.mp3", alafasy[1].files[255].url)
    }

    @Test
    fun theIdOfAPackLeadsBackToItsReciterAndSurah() {
        assertEquals("ar.husary" to 112, RecitationPacks.reciterAndSurah(RecitationPacks.packId("ar.husary", 112)))
        assertFailsWith<IllegalArgumentException> { RecitationPacks.reciterAndSurah("translation:en.sahih") }
    }

    @Test
    fun everySizeOfTheListIsTheSizeOfOurOwnFileAndNoFileHasAHash() {
        for (reciter in RecitationPacks.downloadable(catalog)) {
            val packs = RecitationPacks.packsOf(catalog, reciter, metadata) { "Surah $it" }
            for (pack in packs) for (file in pack.files) {
                val ours = AssetFiles.file("Audio/AlQuranCloud/${reciter.folder}/${file.path.substringAfterLast('/')}")
                assertEquals(ours.length(), file.bytes, file.path)
                assertNull(file.sha256, file.path)
            }
        }
    }

    @Test
    fun aSurahInstallsFromItsOwnBytesAndThePlayerFindsItWhereItLooks() {
        val pack = alafasy[111]
        val served = pack.files.associate { it.url to AssetFiles.file("Audio/AlQuranCloud/ar.alafasy-64kbps/${it.path.substringAfterLast('/')}").readBytes() }.toMutableMap()
        val store = DownloadStore(root)
        runBlocking { PackInstaller(FakeFetcher(files, served), store, files).install(pack) {} }
        assertTrue(store.isReady(pack))
        // Every ayah arrived byte for byte, in the folder the player reads.
        for (file in pack.files) assertContentEquals(served.getValue(file.url), File(store.pathOf(file).toString()).readBytes(), file.path)
        val library = FolderAudioLibrary("$root/Audio")
        assertEquals(store.pathOf(pack.files[1]).toString(), library.fileOf(Reciters.Alafasy, AyahRef(112, 1)))
        assertEquals(store.pathOf(pack.files[0]).toString(), library.fileOf(Reciters.Alafasy, AyahRef(1, 1)))
        assertEquals(null, library.fileOf(Reciters.Alafasy, AyahRef(111, 1)))
    }

    @Test
    fun aListThatDoesNotMatchTheReciterOrTheSurahIsRefusedWithWhatIsWrong() {
        val otherFolder = catalog.replaceFirst("|ar.alafasy-64kbps|", "|somewhere-else|")
        assertTrue(assertFailsWith<IllegalArgumentException> { RecitationPacks.packsOf(otherFolder, Reciters.Alafasy, metadata) { "x" } }.message!!.contains("somewhere-else"))
        // Every reciter has an Al-Fatiha, so the line is changed inside the block of Alafasy, not in the first one of the list.
        val alafasyAt = catalog.indexOf("reciter|ar.alafasy|")
        val shifted = catalog.substring(0, alafasyAt) + catalog.substring(alafasyAt).replaceFirst("\n001002|2|", "\n001003|2|")
        assertTrue(assertFailsWith<IllegalArgumentException> { RecitationPacks.packsOf(shifted, Reciters.Alafasy, metadata) { "x" } }.message!!.contains("expected 001002"))
        assertTrue(assertFailsWith<IllegalArgumentException> { RecitationPacks.packsOf(catalog, Reciters.RaadAlKurdi, metadata) { "x" } }.message!!.contains("mp3quran.221"))
    }
}
