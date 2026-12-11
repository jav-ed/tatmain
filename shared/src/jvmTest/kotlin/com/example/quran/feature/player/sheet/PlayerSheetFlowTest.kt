package com.example.quran.feature.player.sheet

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.settings.SettingsStore
import com.example.quran.feature.surahlist.SURAH_SEARCH_HINT
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The full player that opens from the bar, and the offer in the reader to change over to another surah. */
@OptIn(ExperimentalTestApi::class)
class PlayerSheetFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2, 3, 6)))

    private fun runReader(store: SettingsStore = newStore(), flow: SkikoComposeUiTest.() -> Unit) =
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), player = player, flow = flow)

    private fun SkikoComposeUiTest.openThePlayer() {
        onNodeWithContentDescription("Listen to this surah").performClick()
        assertShown("Ayah 34 of 286 · ", substring = true)
        onNodeWithText("Ayah 34 of 286 · ", substring = true).performClick()
        assertShown("Ayah 34 of 286")
    }

    // The sheet has three pages, one tab each: "Current ayah" is open when it opens, "Go to" holds the ways out and the skips by five and ten, "Options" holds the reciter, the choices and stopping.
    private fun SkikoComposeUiTest.openPage(tab: String) = onNodeWithText(tab).performClick()

    // The voices are on the page of the reciters: the row of the sheet opens it, a voice has a page of its own, and the choice is made there. The reciter is the first row of the page, in view as it opens.
    private fun SkikoComposeUiTest.chooseHusaryFromThePlayer() {
        openPage("Options")
        onNodeWithText("Reciter").performClick()
        onNodeWithText("Mahmoud Khalil Al-Husary").performClick()
        onNodeWithText("Use this reciter").performClick()
    }

    @Test
    fun theStepButtonsMoveByOneFiveAndTenAyahs() = runReader {
        openThePlayer()

        // The step by one stands at the foot of every page, the skips by five and ten are on the page "Go to".
        openPage("Go to")
        onNodeWithContentDescription("Forward 5 ayat").performClick()
        assertShown("Ayah 39 of 286")
        onNodeWithContentDescription("Back 10 ayat").performClick()
        assertShown("Ayah 29 of 286")
        onNodeWithContentDescription("Next ayah").performClick()
        assertShown("Ayah 30 of 286")
        onNodeWithContentDescription("Previous ayah").performClick()
        assertShown("Ayah 29 of 286")
        onNodeWithContentDescription("Next ayah").performClick()
        assertShown("Ayah 30 of 286")
        // The queue starts with the Bismillah of 1:1, so ayah 30 is the file at 30.
        assertEquals(30, engine.index)
    }

    @Test
    fun goToASurahFromThePlayerPlaysTheChosenOneAndTheReaderShowsIt() = runReader {
        openThePlayer()
        openPage("Go to")

        onNodeWithText("Go to a surah").performClick()
        assertShown("You are listening to 2. Al-Baqara, revealed in Madinah")
        // Al-Baqara was revealed in Madinah, and so was the third: the second row is the next from Makkah, the sixth.
        onNodeWithText("Next from Makkah").performClick()

        // The sheet is the player again, now at the chosen surah.
        assertShown("Ayah 1 of 165")
        assertShown("6. Al-An'aam")
        assertTrue(engine.files.first().endsWith("001001.mp3"))
        assertTrue(engine.files.any { it.endsWith("006001.mp3") })
    }

    @Test
    fun theSurahBeforeAndAfterAreOffered() = runReader {
        openThePlayer()
        openPage("Go to")

        assertShown("Previous surah")
        assertShown("Next surah")
        onNodeWithText("Next surah").performClick()
        assertShown("Ayah 1 of 200")
    }

    @Test
    fun aNewReciterCarriesOnFromTheSameAyahInTheNewVoice() {
        val store = newStore()
        runReader(store) {
            openThePlayer()

            chooseHusaryFromThePlayer()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { engine.files.firstOrNull()?.contains("ar.husary-64kbps") == true }
            // The sheet closed when the page of the reciters opened, the player carries on in the bar from the same ayah.
            assertEquals(34, engine.index)
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.reciterId == Reciters.Husary.id }
        }
    }

    @Test
    fun aPausedRecitationStaysPausedInTheNewVoice() = runReader {
        openThePlayer()
        // The bar and the full player each have a pause button. The sheet and its scrim cover the bar, so a touch reaches the sheet's, which comes last.
        onAllNodes(hasContentDescription("Pause")).onLast().performClick()
        assertTrue(engine.paused)

        chooseHusaryFromThePlayer()

        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { engine.files.firstOrNull()?.contains("ar.husary-64kbps") == true }
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { engine.paused }
    }

    @Test
    fun stoppingFromTheFullPlayerClosesIt() = runReader {
        openThePlayer()
        openPage("Options")

        scrollToTheEndAndClick("Stop and close the player")

        assertTrue(engine.stopped)
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Ayah 34 of 286").isEmpty() }
        // With nothing in the player the reader's bar has its listen button again.
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Listen to this surah").isNotEmpty() }
    }

    // The sheet opens over any screen; from the list of surahs the row shows the reader at the ayah that plays (A20) and the sheet closes behind it.
    @Test
    fun theSheetShowsThePlayingAyahInTheReaderFromAnotherScreen() = runReader {
        onNodeWithContentDescription("Listen to this surah").performClick()
        assertShown("Ayah 34 of 286 · ", substring = true)
        onNodeWithContentDescription("Back").performClick()
        assertOnAllSurahs()
        onNodeWithText("Ayah 34 of 286 · ", substring = true).performClick()
        assertShown("Ayah 34 of 286")
        openPage("Go to")

        onNodeWithText("Show in the reader").performClick()

        assertShown("2. Al-Baqara")
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Ayah 34 of 286").isEmpty() }
    }

    // The way back to the choice of surahs: the list the reader came from opens, the sheet closes behind it, and one Back goes on to the main menu, not to the reader that was left.
    @Test
    fun allSurahsLeadsBackToTheListAndTheSheetClosesBehindIt() = runReader {
        openThePlayer()
        openPage("Go to")
        assertNotDescribed(SURAH_SEARCH_HINT)

        onNodeWithText("Go to a surah").performClick()
        onNodeWithText("All surahs").performClick()

        assertOnAllSurahs()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Ayah 34 of 286").isEmpty() }
        backToMainMenu()
    }

    // The banner of another surah being recited has a second way on, to the surah that plays (A20).
    @Test
    fun theBannerOfAnotherSurahLeadsToTheOneThatPlays() {
        player.playFrom(Reciters.Alafasy, surah = 1, surahName = "Al-Faatiha", ayah = 1, ayahCount = 7)
        runReader {
            assertShown("Go to ayah 1")

            onNodeWithText("Go to ayah 1").performClick()

            assertShown("1. Al-Faatiha")
            assertEquals(0, onAllNodesWithText("Al-Faatiha is being recited").size)
        }
    }

    @Test
    fun anotherSurahBeingRecitedOffersToChangeOverToThisOne() {
        // Al-Fatiha plays when the reader opens at Al-Baqara.
        player.playFrom(Reciters.Alafasy, surah = 1, surahName = "Al-Faatiha", ayah = 1, ayahCount = 7)
        runReader {
            assertShown("Al-Faatiha is being recited")
            assertShown("Recite Al-Baqara instead")

            onNodeWithText("Recite Al-Baqara instead").performClick()

            assertShown("Ayah 34 of 286 · ", substring = true)
            assertTrue(engine.files.first().endsWith("001001.mp3"))
            assertEquals(34, engine.index)
            assertEquals(0, onAllNodesWithText("Recite Al-Baqara instead").size)
        }
    }
}
