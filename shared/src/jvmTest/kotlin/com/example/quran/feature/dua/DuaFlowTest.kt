package com.example.quran.feature.dua

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.SecondPlayer
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.feature.reader.share.ImageSharer
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The duas section on its way through the app: the first page and its search, the page of a topic and its search, the way to the reader and back, and the arrows. The rows are made up (plain names) and their places are only numbers;
 * the two topics carry real ids, because the app draws an emblem for each id and stops on one it does not know.
 */
@OptIn(ExperimentalTestApi::class)
class DuaFlowTest : FlowTest() {
    private val file = """
        {"version":2,"categories":[{"id":"essentials","title":"Made up topic"},{"id":"forgiveness-mercy","title":"Another topic"}],"duas":[
            {"id":"one","category":"essentials","title":"Made up one","quran":["2:5-6"]},
            {"id":"two","category":"essentials","title":"Made up two","quran":["2:8"]},
            {"id":"three","category":"forgiveness-mercy","title":"Made up three","quran":["2:10"]}]}
    """.trimIndent()

    // One dua of five passages (one ayah each), the fewest that give the page its pill, in a topic of its own.
    private val manyPassages = """
        {"version":2,"categories":[{"id":"essentials","title":"Made up topic"}],"duas":[
            {"id":"many","category":"essentials","title":"Made up many","quran":["2:1","2:2","2:3","2:4","2:5"]}]}
    """.trimIndent()

    private fun runDuas(route: String, ready: String, duas: String = file, flow: SkikoComposeUiTest.() -> Unit) =
        runApp(newStore(), ready = ready, startRoutes = parseStartRoute(route), duasFile = duas, flow = flow)

    // Hearing a dua: two fake engines stand for the two players, the recitation's own and the one of the dua, and the second player joins them as the platform's does.
    private val recitationEngine = FakeAudioEngine()
    private val duaEngine = FakeAudioEngine()
    private val recitation = PlaybackController(recitationEngine, FakeAudioLibrary(surahs = setOf(1, 2)))
    private val secondPlayer = SecondPlayer(recitation, PlaybackController(duaEngine, FakeAudioLibrary(surahs = setOf(1, 2))), CoroutineScope(Dispatchers.Unconfined))

    private fun runListening(route: String, ready: String, duas: String = file, flow: SkikoComposeUiTest.() -> Unit) =
        runApp(perAyahStore(), ready = ready, startRoutes = parseStartRoute(route), duasFile = duas, player = recitation, secondPlayer = secondPlayer, flow = flow)

    private fun heardFiles() = duaEngine.files.map { it.substringAfterLast('/') }

    // Sending a passage out: the platform's ways to hand a text or a picture to the system's share sheet, as the reader is given them.
    private fun runSharing(route: String, ready: String, shareText: ((String) -> Unit)? = null, shareImage: ImageSharer? = null, flow: SkikoComposeUiTest.() -> Unit) =
        runApp(newStore(), ready = ready, startRoutes = parseStartRoute(route), duasFile = file, shareText = shareText, shareImage = shareImage, flow = flow)

    // The Arabic of an ayah as the imported file has it, never typed.
    private fun importedArabic(surah: Int, ayah: Int): String =
        File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-uthmani.txt").readLines(Charsets.UTF_8).first { it.startsWith("$surah|$ayah|") }.substringAfter("$surah|$ayah|")

    // The recitation that the reader was listening to before the dua was opened.
    private fun startRecitation() = recitation.playFrom(perAyahVoice, surah = 2, surahName = "Al-Baqara", ayah = 1, ayahCount = 286)

    // A short topic: the header says how many duas it holds and how much of the Quran they hold, each row says what its dua is, there is no search field, and a row opens its dua.
    @Test
    fun aTopicShowsWhatItHoldsAndItsRowsAndOpensADua() = runDuas("duas:essentials", ready = "2 duas · 2 passages · 3 ayat") {
        assertShown("2 duas · 2 passages · 3 ayat")
        assertShown("Al-Baqara · ayat 5 to 6")
        assertShown("Al-Baqara · ayah 8")
        assertNotDescribed("Search in Made up topic")

        onNodeWithText("Made up two").performClick()
        assertShown("Open in the reader")

        onNodeWithContentDescription("Back").performClick()
        assertShown("2 duas · 2 passages · 3 ayat")
    }

    // D2 of the feature table: "Open in the reader" shows the passage in the reader, and the way back returns to the dua.
    @Test
    fun aDuaOpensTheReaderAtItsPassageAndBackComesBackToTheDua() = runDuas("duas:essentials:one", ready = "Made up one") {
        onNodeWithText("Open in the reader").performClick()
        assertShown("2. Al-Baqara")

        onNodeWithContentDescription("Back").performClick()

        assertShown("Open in the reader")
        assertShown("Made up one")
    }

    // A passage is heard on its own player while the recitation that was playing waits where it was; Pause and Go on keep the recitation waiting, and when the passage has ended the recitation goes on by itself.
    @Test
    fun aPassageIsHeardOnItsOwnWhileTheRecitationWaitsAndComesBack() = runListening("duas:essentials:one", ready = "Made up one") {
        startRecitation()

        onNodeWithText("Listen").performScrollTo().performClick()
        assertShown("Pause")
        assertEquals(listOf("002005.mp3", "002006.mp3"), heardFiles())
        assertTrue(recitationEngine.paused)

        onNodeWithText("Pause").performClick()
        assertShown("Go on")
        assertTrue(recitationEngine.paused)

        onNodeWithText("Go on").performClick()
        assertShown("Pause")

        duaEngine.finish()
        assertShown("Listen")
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { !recitationEngine.paused }
    }

    // The whole dua is heard from its hero, passage after passage, and each card says that it is the one that sounds.
    @Test
    fun theWholeDuaIsHeardPassageAfterPassage() = runListening("duas:essentials:many", ready = "Made up many", duas = manyPassages) {
        onNodeWithText("Listen to the whole dua").performClick()
        assertDescribed("Pause, passage 1")
        // The first ayah of a surah is led by the Bismillah.
        assertEquals(listOf("001001.mp3", "002001.mp3"), heardFiles())

        duaEngine.finish()
        assertDescribed("Pause, passage 2")
        assertEquals(listOf("002002.mp3"), heardFiles())
    }

    // The Share of a card opens the reader's own choice over the dua; the text goes to the system as the reader sends it (the Arabic of the imported file first, then the credit) and the sheet goes.
    @Test
    fun aPassageIsSharedAsTextThroughTheReadersSheets() {
        val shared = mutableListOf<String>()
        runSharing("duas:essentials:two", ready = "Made up two", shareText = { shared += it }, shareImage = { _, _ -> }) {
            onNodeWithText("Share").performScrollTo().performClick()
            assertShown("Share this passage")
            onNodeWithText("Share as text").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { shared.isNotEmpty() }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Share this passage").isEmpty() }
        }

        // The passage of the second dua is 2:8.
        assertTrue(shared.single().startsWith(importedArabic(2, 8)), "the shared text does not start with the imported Arabic of 2:8")
        assertTrue(shared.single().contains("Arabic text: Tanzil Project, tanzil.net"), "the credit line is missing")
    }
}
