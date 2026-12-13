package com.example.quran.feature.player

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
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
import kotlin.test.assertTrue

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
    fun theListenButtonPlaysFromTheFirstAyahInViewAndTheBarShowsIt() = runReader {
        onNodeWithContentDescription("Listen to this surah").performClick()

        assertShown("Ayah 34 of 286 · ", substring = true)
        assertShown(perAyahVoice.name, substring = true)
        // The Bismillah of 1:1 leads the queue of a surah like this one, so ayah 34 is the file at 34.
        assertEquals(34, engine.index)
        assertEquals(287, engine.files.size)
    }

    // The bar is calm: the face, the words and one button. The steps and the stop are in the full player, see PlayerSheetFlowTest.
    // One place for the button that plays: the bar above the reader has it while the player holds nothing, and hands it over to the player bar at the foot as soon as a surah is loaded.
    @Test
    fun theListenButtonOfTheReaderLeavesWhileThePlayerHoldsASurah() = runReader {
        assertDescribed("Listen to this surah")

        onNodeWithContentDescription("Listen to this surah").performClick()

        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Listen to this surah").isEmpty() }
        assertShown("Ayah 34 of 286 · ", substring = true)
        assertNotDescribed("Pause the recitation")
        // The other tool of the bar stays where it is.
        assertDescribed("Change how the Quran is shown")
    }

    @Test
    fun theBarPausesAndResumes() = runReader {
        onNodeWithContentDescription("Listen to this surah").performClick()
        assertShown("Ayah 34 of 286 · ", substring = true)
        assertEquals(0, onAllNodesWithContentDescription("Next ayah").size)
        assertEquals(0, onAllNodesWithContentDescription("Close the player").size)

        onNodeWithContentDescription("Pause").performClick()
        assertTrue(engine.paused)
        assertDescribed("Play")
        onNodeWithContentDescription("Play").performClick()
        assertEquals(false, engine.paused)
    }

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

    // The way back (A20): while the ayah that plays is in view there is none, once the reader has moved on by hand it names the ayah, and a tap brings the ayah back.
    @Test
    fun aReaderWhoMovedOnByHandHasAWayBackToTheAyahThatPlays() = runReader {
        onNodeWithContentDescription("Listen to this surah").performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { recitedAyahNodes().isNotEmpty() }
        assertEquals(0, onAllNodesWithText("Back to ayah 34").size)

        onAllNodes(hasScrollAction())[0].performScrollToIndex(150)
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Back to ayah 34").isNotEmpty() && recitedAyahNodes().isEmpty() }

        onNodeWithText("Back to ayah 34").performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { recitedAyahNodes().isNotEmpty() && onAllNodesWithText("Back to ayah 34").isEmpty() }
    }

    @Test
    fun theReciterChosenInTheSettingsIsTheVoiceThatPlays() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(reciterId = Reciters.Husary.id)) }
        runReader(store) {
            onNodeWithContentDescription("Listen to this surah").performClick()

            assertShown("Mahmoud Khalil Al-Husary", substring = true)
            assertTrue(engine.files.first().contains("ar.husary-64kbps"))
        }
    }

    @Test
    fun audioThatIsNotOnTheDeviceIsSaidSoAndOnlyCloseIsLeft() = runReader(player = PlaybackController(FakeAudioEngine(), FakeAudioLibrary(surahs = emptySet()))) {
        onNodeWithContentDescription("Listen to this surah").performClick()

        assertShown("The audio of ${perAyahVoice.name} for 1:1 is not on this device yet")
        assertEquals(0, onAllNodesWithContentDescription("Pause").size)
        onNodeWithContentDescription("Close the player").performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("The audio of ${perAyahVoice.name} for 1:1 is not on this device yet").isEmpty() }
    }

    @Test
    fun thePlayerStaysWhenTheReaderGoesBackToTheList() = runReader {
        onNodeWithContentDescription("Listen to this surah").performClick()
        assertShown("Ayah 34 of 286 · ", substring = true)

        onNodeWithContentDescription("Back").performClick()

        // The All surahs page, known by its search field.
        assertOnAllSurahs()
        assertShown("Ayah 34 of 286 · ", substring = true)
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

    @Test
    fun aSurahWithoutTimesPlaysWholeAndMarksNoAyah() {
        val perSurahEngine = FakeAudioEngine()
        runWithRaad(PlaybackController(perSurahEngine, FakeAudioLibrary(surahs = setOf(100))), startRoute = "reader:100:1", ready = "Listen to this surah") {
            onNodeWithContentDescription("Listen to this surah").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodes(androidx.compose.ui.test.hasText("Whole surah · ", substring = true)).fetchSemanticsNodes().isNotEmpty() }
            assertEquals(0L, perSurahEngine.position)
            assertEquals(0, recitedAyahNodes().size)
            // The player bar pauses what plays; the bar of the reader has no second button for it.
            assertNotDescribed("Pause the recitation")
            onNodeWithContentDescription("Pause").performClick()
            assertTrue(perSurahEngine.paused)
        }
    }
}
