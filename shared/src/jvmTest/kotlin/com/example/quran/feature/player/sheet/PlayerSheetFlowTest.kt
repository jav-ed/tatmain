package com.example.quran.feature.player.sheet

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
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
import com.example.quran.feature.player.sheet.face.CHANGE_RECITER
import com.example.quran.feature.player.full.CLOSE_FULL_SCREEN
import com.example.quran.feature.player.sheet.face.CLOSE_PLAYER
import com.example.quran.feature.player.sheet.face.FULL_SCREEN
import com.example.quran.feature.player.sheet.pages.BACK_TO_PLAYER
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

    private fun runReader(store: SettingsStore = perAyahStore(), flow: SkikoComposeUiTest.() -> Unit) =
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), player = player, flow = flow)

    private fun SkikoComposeUiTest.openThePlayer() {
        onNodeWithContentDescription("Listen to this surah").performClick()
        assertShown("Ayah 34 of 286 · ", substring = true)
        onNodeWithText("Ayah 34 of 286 · ", substring = true).performClick()
        assertShown("Ayah 34 of 286")
    }

    // The sheet is one face with two doors: "Go to" holds the ways out and the skips by five and ten, "Options" holds the reciter, the choices and stopping. A door opens a page with the way back in its corner.
    private fun SkikoComposeUiTest.openPage(door: String) = onNodeWithText(door).performClick()

    // The voices are on the page of the reciters: the reciter's face and name on the face of the sheet open it (one tap), and a tap on a face takes the voice.
    private fun SkikoComposeUiTest.chooseHusaryFromThePlayer() {
        onNodeWithContentDescription(CHANGE_RECITER).performClick()
        onNodeWithText("Mahmoud Khalil Al-Husary").performClick()
    }

    @Test
    fun theStepButtonsMoveByOneFiveAndTenAyahs() = runReader {
        openThePlayer()

        // The step by one stands in the controls of the face, the skips by five and ten are on the page "Go to", whose arrow leads back to the face. The page has no head, so where the recitation is
        // is read from the bar behind the sheet ("Ayah 39 of 286 · reciter", one node) and from the pinned line ("Ayah 39").
        openPage("Go to")
        onNodeWithContentDescription("Forward 5 ayat").performClick()
        assertShown("Ayah 39 of 286 · ", substring = true)
        assertShown("Ayah 39")
        onNodeWithContentDescription("Back 10 ayat").performClick()
        assertShown("Ayah 29 of 286 · ", substring = true)
        onNodeWithContentDescription(BACK_TO_PLAYER).performClick()
        onNodeWithContentDescription("Next ayah").performClick()
        assertShown("Ayah 30 of 286")
        onNodeWithContentDescription("Previous ayah").performClick()
        assertShown("Ayah 29 of 286")
        onNodeWithContentDescription("Next ayah").performClick()
        assertShown("Ayah 30 of 286")
        // The queue starts with the Bismillah of 1:1, so ayah 30 is the file at 30.
        assertEquals(30, engine.index)
    }

    // The way down in the corner of the face is the visible way out; the pause stays in a pinned line on the pages of the doors, so the recitation can be stopped from there.
    @Test
    fun theWayDownClosesTheSheetAndThePageOfADoorKeepsThePauseInView() = runReader {
        openThePlayer()
        openPage("Options")
        onNodeWithContentDescription(BACK_TO_PLAYER).assertExists()
        // Two pauses: the one of the bar behind the sheet and the one of the pinned line.
        assertEquals(2, onAllNodesWithContentDescription("Pause").size)
        onNodeWithContentDescription(BACK_TO_PLAYER).performClick()

        onNodeWithContentDescription(CLOSE_PLAYER).performClick()

        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription(CLOSE_PLAYER).isEmpty() }
        // The recitation goes on in the bar.
        assertEquals(false, engine.stopped)
    }

    // The door in the head opens one ayah alone over the whole window; it goes on with the recitation, and Back leaves it for the page under it while the recitation goes on.
    @Test
    fun theFullViewShowsTheRecitedAyahAloneAndBackLeavesIt() = runReader {
        openThePlayer()
        onNodeWithContentDescription(FULL_SCREEN).performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodes(hasTestTag("full-ayah-2:34")).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithContentDescription("Next ayah").performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodes(hasTestTag("full-ayah-2:35")).fetchSemanticsNodes().isNotEmpty() }

        systemBack()

        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription(CLOSE_FULL_SCREEN).isEmpty() }
        assertShown("Ayah 35 of 286 · ", substring = true)
        assertEquals(false, engine.stopped)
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
    fun backFromChoosingASurahReturnsToTheSamePlayer() = runReader {
        openThePlayer()
        openPage("Go to")
        onNodeWithText("Go to a surah").performClick()
        assertShown("Next from Makkah")

        systemBack()

        assertShown("Ayah 34 of 286")
        assertMissing("Next from Makkah")
        onNodeWithContentDescription(CLOSE_PLAYER).performClick()
        assertShown("2. Al-Baqara")
    }

    @Test
    fun theSurahBeforeAndAfterAreOffered() = runReader {
        openThePlayer()
        openPage("Go to")

        assertShown("Previous surah")
        assertShown("Next surah")
        onNodeWithText("Next surah").performClick()
        // The page has no head: the new surah is read from the bar behind the sheet.
        assertShown("Ayah 1 of 200 · ", substring = true)
    }

    @Test
    fun aNewReciterCarriesOnFromTheSameAyahInTheNewVoice() {
        val store = perAyahStore()
        runReader(store) {
            openThePlayer()

            chooseHusaryFromThePlayer()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { engine.files.firstOrNull()?.contains("ar.husary-64kbps") == true }
            // The sheet closed when the page of the reciters opened, the player carries on in the bar from the same ayah.
            assertEquals(34, engine.index)
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.reciterId == Reciters.Husary.id }
        }
    }

    // The row "Reciter" of the page of the options leads to the same page of the reciters as the face does.
    @Test
    fun theOptionsOfferTheReciterToo() = runReader {
        openThePlayer()
        openPage("Options")
        onNodeWithText("Reciter").performClick()
        assertShown("Mahmoud Khalil Al-Husary")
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
        player.playFrom(perAyahVoice, surah = 1, surahName = "Al-Faatiha", ayah = 1, ayahCount = 7)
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
        player.playFrom(perAyahVoice, surah = 1, surahName = "Al-Faatiha", ayah = 1, ayahCount = 7)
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
