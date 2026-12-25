package com.example.quran.feature.player.sheet

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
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
}
