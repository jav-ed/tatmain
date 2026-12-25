package com.example.quran.feature.player

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.SettingsStore
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** Listening, through the screens a reader uses: the listen button, the player bar and the follow-along in the reader. */
@OptIn(ExperimentalTestApi::class)
class AudioFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2)))

    private fun runReader(store: com.example.quran.core.settings.SettingsStore = perAyahStore(), player: PlaybackController = this.player, flow: SkikoComposeUiTest.() -> Unit) =
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), player = player, flow = flow)

    private fun SkikoComposeUiTest.recitedAyahNodes() =
        onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Being recited")).fetchSemanticsNodes()

    @Test
    fun holdingAnAyahOffersToListenFromThere() = runReader {
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[0].performTouchInput { longClick() }
        onNodeWithContentDescription("Listen from this ayah").performClick()

        assertShown("Ayah 34 of 286 · ", substring = true)
        // The sheet closes behind the choice.
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Ayah 34").isEmpty() }
    }

    @Test
    fun theReaderMarksTheRecitedAyahAndFollowsItOutOfView() = runReader {
        onNodeWithContentDescription("Listen to this surah").performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { recitedAyahNodes().isNotEmpty() }

        // The player moves on far past what is on screen, the reader scrolls there by itself.
        engine.listener!!.onItem(120)
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Ayah 120 of 286 · ", substring = true).isNotEmpty() && recitedAyahNodes().isNotEmpty() }
    }

    @Test
    fun audioThatIsNotOnTheDeviceIsSaidSoAndOnlyCloseIsLeft() = runReader(player = PlaybackController(FakeAudioEngine(), FakeAudioLibrary(surahs = emptySet()))) {
        onNodeWithContentDescription("Listen to this surah").performClick()

        assertShown("The audio of ${perAyahVoice.name} for 1:1 is not on this device yet")
        assertEquals(0, onAllNodesWithContentDescription("Pause").size)
        onNodeWithContentDescription("Close the player").performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("The audio of ${perAyahVoice.name} for 1:1 is not on this device yet").isEmpty() }
    }

    // A recitation in one file per surah: the ayah is read off the position, and the fake library starts every ayah ten seconds after the one before.
    private fun runWithRaad(player: PlaybackController, startRoute: String = "reader:2:34", ready: String = "2. Al-Baqara", flow: SkikoComposeUiTest.() -> Unit) {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(reciterId = Reciters.RaadAlKurdi.id)) }
        runApp(store, ready = ready, startRoutes = parseStartRoute(startRoute), player = player, flow = flow)
    }

    @Test
    fun aRecitationPerSurahStartsAtTheAyahInViewAndFollowsThePosition() {
        val perSurahEngine = FakeAudioEngine()
        runWithRaad(PlaybackController(perSurahEngine, FakeAudioLibrary(surahs = setOf(2)))) {
            onNodeWithContentDescription("Listen to this surah").performClick()

            assertShown("Ayah 34 of 286 · ", substring = true)
            assertShown("Raad Al-Kurdi", substring = true)
            assertEquals(1, perSurahEngine.items.size)
            assertEquals(330_000L, perSurahEngine.position)

            // The recording moves on far past what is on screen: the bar and the reader follow, with nobody calling anything.
            perSurahEngine.position = 1_200_000L
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Ayah 121 of 286 · ", substring = true).isNotEmpty() && recitedAyahNodes().isNotEmpty() }
        }
    }
}
