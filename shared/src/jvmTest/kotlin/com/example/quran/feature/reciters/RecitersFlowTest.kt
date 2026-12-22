package com.example.quran.feature.reciters

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FolderAudioLibrary
import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.kinds.RecitationPacks
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.settings.DEFAULT_RECITER_ID
import com.example.quran.navigation.parseStartRoute
import com.example.quran.testing.AssetFiles
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The reciters as a reader goes through them: the overview, a short hearing that is fetched first when the voice is not on the phone, the choice of a voice,
 * and a surah of a recitation asked for, thanked for and put where the player looks. Our own copy of the Islamic Network files stands in for the network,
 * so the bytes that arrive are the ones the manifest records. Only our own words and numbers are checked, never a recitation heard.
 */
@OptIn(ExperimentalTestApi::class)
class RecitersFlowTest : FlowTest() {
    private val assets = File(System.getProperty("quran.assets.dir"))
    private val catalog = File(System.getProperty("quran.assets.dir"), "Code/download_catalog_recitations.txt").readText()
    private val metadata = TanzilMetadataParser.parse(File(assets, "Text/Tanzil/quran-data.xml").readText())
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val husary = Reciters.Husary

    // What the network serves: every ayah file of the surahs the tests ask for, from our own copy.
    private val served = mutableMapOf<String, ByteArray>().also { map ->
        for (surah in listOf(1, 112)) {
            RecitationPacks.packsOf(catalog, husary, metadata) { "$it" }[surah - 1].files.forEach {
                map[it.url] = AssetFiles.file("Audio/AlQuranCloud/${husary.folder}/${it.path.substringAfterLast('/')}").readBytes()
            }
        }
    }
    private val support = DownloadSupport(root.toString(), FakeFetcher(files, served))
    private val engine = FakeAudioEngine()
    private val player = PlaybackController(engine, FolderAudioLibrary("$root/Audio"))

    @AfterTest
    fun cleanUp() {
        files.deleteRecursively(root, mustExist = false)
    }

    private fun run(route: String, ready: String, flow: SkikoComposeUiTest.() -> Unit) =
        runApp(newStore(), startRoutes = parseStartRoute(route), ready = ready, player = player, downloads = support, flow = flow)

    @Test
    fun thePageShowsTheReadersVoiceOnItsStageAndEveryOtherVoiceAsAFace() = run("reciters", ready = "Your reciter") {
        assertShown(Reciters.byId(DEFAULT_RECITER_ID).name)
        assertShown("All voices")
        assertShown("Mahmoud Khalil Al-Husary")
        // Where a recitation stands is said for the reader's own voice only; the sizes of the others are on their pages.
        assertEquals(1, onAllNodesWithText("Not on this phone", substring = true).size)
        // The list is long: a voice far down it is composed when the list is scrolled to it.
        onNode(hasScrollAction()).performScrollToNode(hasText("Raad Al-Kurdi"))
        assertShown("Raad Al-Kurdi")
        // The stage stays in sight while the faces scroll.
        assertShown("Your reciter")
        // A long press opens the page of a voice without taking it.
        onNodeWithText("Raad Al-Kurdi").performTouchInput { longClick() }
        assertShown("Use this reciter")
        assertShown("Rewayat Hafs A'n Assem - Murattal")
    }

    @Test
    fun aTapTakesAVoiceWhichIsFetchedAndHeardAndTheNextTapLetsTheNextOneBeHeard() {
        val store = newStore()
        runApp(store, startRoutes = parseStartRoute("reciters"), ready = "Your reciter", player = player, downloads = support) {
            onNodeWithText("Mahmoud Khalil Al-Husary").performClick()
            assertShown("Not on this phone")
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.reciterId == husary.id }
            // Taking a voice is silent: only the ring of the stage makes it heard.
            assertEquals(PlayerState.Idle, player.state.value)
            onNodeWithContentDescription("Hear a short recitation by Mahmoud Khalil Al-Husary").performClick()

            // The seven ayah files of Al-Fatiha arrived in the folder the player reads and the player plays them once, as a sample.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { engine.files.size == 7 }
            assertEquals((1..7).map { "$root/Audio/${husary.folder}/00100$it.mp3" }, engine.files)
            val playing = assertIs<PlayerState.Playing>(player.state.value)
            assertTrue(playing.sample)
            assertEquals(husary, playing.reciter)
            assertShown("1 of 114 surahs on this phone")
            assertDescribed("Stop the recitation of Mahmoud Khalil Al-Husary")

            // Another face while one is heard: the old hearing ends and the new voice is asked for.
            onNodeWithText("Abdul Rahman Al-Sudais").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { (player.state.value as? PlayerState.Playing)?.reciter != husary }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.reciterId == Reciters.Sudais.id }
        }
    }

    @Test
    fun aVoiceCanAlsoBeTakenOnItsOwnPage() {
        val store = newStore()
        runApp(store, startRoutes = parseStartRoute("reciter:ar.husary"), ready = "Use this reciter", player = player, downloads = support) {
            onNodeWithText("Use this reciter").performClick()
            assertShown("This is your reciter")
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.reciterId == husary.id }
        }
    }

    @Test
    fun aSurahOfARecitationIsAskedForThankedForAndPutWherePlayerLooks() = run("reciter:ar.husary", ready = "Use this reciter") {
        val surah = metadata.surah(112)
        val row = "112 · ${surah.transliteratedName}"
        // The surahs come from the list of the recitations, read after the page is shown and now 37 thousand lines long (six reciters): wait until they are there.
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("All 114 surahs").isNotEmpty() }
        // The list is lazy: the row of surah 112 is built when the list is scrolled to it.
        onNode(hasScrollAction()).performScrollToNode(hasText(row))
        onNodeWithText(row).performClick()

        // The ask names the reciter's surah, where it comes from and the terms in one line.
        assertShown("Offered freely by the Islamic Network")
        onNodeWithText("Get it").performClick()

        // The end of the story: alhamdulillah, and the thanks for the network and the reciter with the du'a, because the network is an Islamic institution.
        assertShown("Alhamdulillah, it is installed.")
        assertShown("JazakAllahu khairan, Islamic Network and Mahmoud Khalil Al-Husary. May Ar-Rahman accept from them and reward them in this life and the next.")
        assertTrue(File("$root/Audio/${husary.folder}/112001.mp3").exists())
        assertTrue(File("$root/Audio/${husary.folder}/112004.mp3").exists())
        assertEquals(4, File("$root/Audio/${husary.folder}").listFiles { file -> file.name.startsWith("112") }!!.size)
    }

    @Test
    fun theWholeRecitationIsAskedForWithItsSizeBeforeAnythingIsGotAndClosingChangesNothing() = run("reciter:ar.husary", ready = "Use this reciter") {
        assertShown("The recitation")
        onNodeWithText("All 114 surahs").performClick()
        assertShown("114 surahs from cdn.islamic.network.")
        assertShown("up to 1.2 GB")
        assertShown("the app only fetches them from their source, unchanged", substring = true)
        onNodeWithContentDescription("Close").performClick()
        assertTrue(!File("$root/Audio").exists() || File("$root/Audio").walkTopDown().none { it.isFile })
    }

    @Test
    fun theSourceOfTheVoiceAndTheCreditOfItsPhotographAreAtTheTopOfThePageAboveTheSurahs() = run("reciter:ar.husary", ready = "Use this reciter") {
        // The list of surahs arrives a moment after the page, wait for it before measuring.
        assertShown("The recitation")
        val sourceTop = onNodeWithText("These files come from alquran.cloud", substring = true).fetchSemanticsNode().boundsInRoot.top
        val surahsTop = onNodeWithText("All 114 surahs").fetchSemanticsNode().boundsInRoot.top
        assertTrue(sourceTop < surahsTop, "The source line ($sourceTop) is not above the surahs ($surahsTop)")
        assertShown("Photograph by Zubairkhan1, Public domain.")
    }

    @Test
    fun theSettingsOpenTheReciters() = runApp(newStore(), startRoutes = parseStartRoute("settings:topics"), ready = "Sources and credits", player = player, downloads = support) {
        onNodeWithText("Reciter").performScrollTo().performClick()
        assertShown("Your reciter")
        assertDescribed("Search ${Reciters.all.size} voices")
    }
}
