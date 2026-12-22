package com.example.quran.feature.dua

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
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

    // A topic of nine duas, one more than the eight a topic may have without a search field of its own.
    private val nineDuas = """
        {"version":2,"categories":[{"id":"essentials","title":"Made up topic"}],"duas":[
            ${(1..9).joinToString(",") { """{"id":"nine-$it","category":"essentials","title":"Made up $it","quran":["2:$it"]}""" }}]}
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

    // The foot ends the page under the stage and the passages, below the window of a test. The page may still be changing its dua, so the scroll is tried until the foot of the right dua is there.
    private fun SkikoComposeUiTest.footSays(place: String) =
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runCatching { onNode(hasScrollAction()).performScrollToNode(hasText(place)) }.isSuccess }

    // The recitation that the reader was listening to before the dua was opened.
    private fun startRecitation() = recitation.playFrom(perAyahVoice, surah = 2, surahName = "Al-Baqara", ayah = 1, ayahCount = 286)

    // The first page: today's dua, the topics and the count are there; a word of a name finds the dua and the page gives way to the hits; a word no name holds shows the empty state;
    // the cross of the field brings the page back; a tile opens its topic.
    @Test
    fun theFirstPageFindsDuasByTheirNamesAndOpensATopic() = runDuas("duas", ready = "Search the names of duas") {
        assertShown("Today's dua")
        assertShown("Made up topic")
        assertShown("3 duas, each with the places it comes from.")

        onNodeWithContentDescription("Search the names of duas").performTextInput("THREE")
        assertShown("Made up three")
        assertMissing("Today's dua")

        onNodeWithContentDescription("Search the names of duas").performTextClearance()
        onNodeWithContentDescription("Search the names of duas").performTextInput("zzz")
        assertShown("No dua has that word in its name")
        assertShown("Try fewer letters.")

        onNodeWithContentDescription("Clear what you typed").performClick()
        assertShown("Today's dua")

        onNodeWithText("Another topic").performClick()
        assertShown("Made up three")
    }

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

    // A topic of more than eight duas has a field of its own: a word shows the duas whose names hold it and hides the header, a word nothing holds shows the empty state, and the cross brings the topic back.
    @Test
    fun aLongTopicHasASearchOfItsOwn() = runDuas("duas:essentials", ready = "Search in Made up topic", duas = nineDuas) {
        assertShown("9 duas", substring = true)
        assertShown("Made up 4")

        onNodeWithContentDescription("Search in Made up topic").performTextInput("up 7")
        assertShown("Made up 7")
        // The rows that do not hold the word fade away before they leave.
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Made up 4").isEmpty() }
        assertMissing("9 duas", substring = true)

        onNodeWithContentDescription("Search in Made up topic").performTextClearance()
        onNodeWithContentDescription("Search in Made up topic").performTextInput("zzz")
        assertShown("No dua has that word in its name")

        onNodeWithContentDescription("Clear what you typed").performClick()
        assertShown("9 duas", substring = true)
        assertShown("Made up 4")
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

    // The foot changes the dua on the page, so Back leaves for the list of the topic and does not step back to the dua before. The foot is the end of the page, so a test scrolls to it as a reader does
    // before it presses: the card may stand below the edge of the window.
    @Test
    fun theFootMovesWithinTheTopicAndBackLeavesForTheList() = runDuas("duas:essentials:one", ready = "Made up one") {
        footSays("1 of 2")
        onNodeWithText("Next dua").performScrollTo().performClick()
        // The foot of the first dua names the second, so its name alone proves nothing: the place "2 of 2" is the proof that the page changed its dua.
        footSays("2 of 2")
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Made up one").isEmpty() }

        onNodeWithContentDescription("Back").performClick()

        assertShown("Made up one")
        assertShown("Made up two")
        // The page of the dua leaves while the list comes in.
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Open in the reader").isEmpty() }
    }

    // The first dua of a topic has no way to the one before; the last dua's card leads back to the topic, and does not pile the topic up twice: Back from the topic goes on to the first page.
    @Test
    fun theFootHasNoWayBeforeTheFirstDuaAndTheLastCardLeadsBackToTheTopic() = runDuas("duas:essentials:one", ready = "Made up one") {
        footSays("1 of 2")
        assertMissing("Previous dua")

        onNodeWithText("Next dua").performScrollTo().performClick()
        footSays("2 of 2")
        onNodeWithText("Previous dua").performScrollTo().performClick()
        footSays("1 of 2")

        onNodeWithText("Next dua").performScrollTo().performClick()
        footSays("2 of 2")
        onNodeWithText("Back to").performScrollTo().performClick()
        assertShown("2 duas · 2 passages · 3 ayat")

        onNodeWithContentDescription("Back").performClick()
        assertShown("Today's dua")
    }

    // The "Aa" button of the bar opens the same reading choices as in the reader. Back returns to this dua.
    @Test
    fun theBarOpensTheReadersChoicesOverTheDua() = runDuas("duas:essentials:one", ready = "Made up one") {
        onNodeWithContentDescription("Change how the Quran is shown").performClick()
        assertShown("How you read")
        assertDescribed("All settings")

        onNodeWithContentDescription("Back").performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("How you read").isEmpty() }
        assertShown("Made up one")
    }

    // A dua of more than three passages: no pill at its top; far down the page the pill names the passage the reader is at and opens the list of passages, which closes again.
    @Test
    fun aLongDuaNamesTheReadersPassageAndOpensTheListOfPassages() = runDuas("duas:essentials:many", ready = "Made up many", duas = manyPassages) {
        assertShown("5 passages · 5 ayat")
        assertNotDescribed("Passage", substring = true)

        onNode(hasScrollAction()).performScrollToNode(hasText("Back to"))
        assertDescribed("Passage 5 of 5")

        onNodeWithContentDescription("Passage 5 of 5").performClick()
        assertShown("Jump to a passage")
        onNodeWithContentDescription("Close the list of passages").performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Jump to a passage").isEmpty() }
    }

    // A build with no second player offers no Listen, and the way into the reader stands alone.
    @Test
    fun aBuildWithNoSecondPlayerOffersNoListen() = runDuas("duas:essentials:one", ready = "Made up one") {
        assertShown("Open in the reader")
        assertMissing("Listen")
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

    // The sound belongs to the page of the dua: a way to another page ends it, and the recitation that waited goes on.
    @Test
    fun leavingThePageEndsWhatWasHeardAndTheRecitationGoesOn() = runListening("duas:essentials:one", ready = "Made up one") {
        startRecitation()
        onNodeWithText("Listen").performScrollTo().performClick()
        assertShown("Pause")

        onNodeWithText("Open in the reader").performScrollTo().performClick()
        assertShown("2. Al-Baqara")

        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { duaEngine.stopped && !recitationEngine.paused }
    }

    // The foot changes the dua on this page, so what was heard of the dua before it ends first.
    @Test
    fun theFootEndsWhatWasHeardBeforeItChangesTheDua() = runListening("duas:essentials:one", ready = "Made up one") {
        onNodeWithText("Listen").performScrollTo().performClick()
        assertShown("Pause")

        // The foot is a lazy item that stands below the card that was scrolled to, so it is brought in by its text before it is pressed.
        onNode(hasScrollAction()).performScrollToNode(hasText("Next dua"))
        onNodeWithText("Next dua").performClick()
        assertShown("2 of 2")

        assertTrue(duaEngine.stopped)
    }

    // A build that can send nothing out offers no Share, and the way into the reader stands alone.
    @Test
    fun aBuildThatCannotSendAnythingOffersNoShare() = runDuas("duas:essentials:one", ready = "Made up one") {
        assertShown("Open in the reader")
        assertMissing("Share")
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

    // The card of the picture is the reader's too: the picture goes under the name of its place, and the sheet goes.
    @Test
    fun aPassageIsSharedAsAPictureUnderTheNameOfItsPlace() {
        val names = mutableListOf<String>()
        runSharing("duas:essentials:two", ready = "Made up two", shareImage = { _, name -> names += name }) {
            // The translation is read in the background, and a card made before it is there has no translation on it.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Loading the translation…").isEmpty() }
            onNodeWithText("Share").performScrollTo().performClick()
            onNodeWithText("Share as an image").performClick()
            assertShown("Share the image")
            onNodeWithText("Share the image").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { names.isNotEmpty() }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Share the image").isEmpty() }
        }

        assertEquals(listOf("tatmain-2-8.png"), names)
    }

    // A build that can send a text but no picture has no card to choose, so the Share of a passage sends the text at once, as the reader's does.
    @Test
    fun withOnlyATextToSendThePassageGoesAtOnce() {
        val shared = mutableListOf<String>()
        runSharing("duas:essentials:two", ready = "Made up two", shareText = { shared += it }) {
            onNodeWithText("Share").performScrollTo().performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { shared.isNotEmpty() }
            assertMissing("Share this passage")
        }

        assertEquals(1, shared.size)
    }
}
