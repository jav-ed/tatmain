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

    // The voices are on the page of the reciters: the reciter's face and name on the face of the sheet open it (one tap), and a tap on a face takes the voice.
    private fun SkikoComposeUiTest.chooseHusaryFromThePlayer() {
        onNodeWithContentDescription(CHANGE_RECITER).performClick()
        onNodeWithText("Mahmoud Khalil Al-Husary").performClick()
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
}
