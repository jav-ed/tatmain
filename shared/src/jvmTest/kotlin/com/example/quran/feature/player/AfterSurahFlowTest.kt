package com.example.quran.feature.player

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.audio.AfterSurah
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.RepeatTimes
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.SettingsStore
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** What happens after a surah, from the player sheet: the choice is saved, the player goes on by it and the reader goes along. */
@OptIn(ExperimentalTestApi::class)
class AfterSurahFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2, 3)))

    private fun runReader(store: com.example.quran.core.settings.SettingsStore = newStore(), startRoute: String = "reader:1:1", ready: String = "1. Al-Faatiha", flow: androidx.compose.ui.test.SkikoComposeUiTest.() -> Unit) =
        runApp(store, ready = ready, startRoutes = parseStartRoute(startRoute), player = player, flow = flow)

    @Test
    fun theChoiceIsOfferedInThePlayerSheetAndSaved() {
        val store = newStore()
        runReader(store) {
            onNodeWithContentDescription("Listen to this surah").performClick()
            assertShown("Ayah 1 of 7 · ", substring = true)
            onNodeWithText("Ayah 1 of 7 · ", substring = true).performClick()
            // The options are the second page of the sheet.
            onNodeWithText("Options").performClick()
            assertShown("When the surah ends")

            onNodeWithText("Play again").performScrollTo().performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.afterSurah == AfterSurah.Repeat }
            assertEquals(AfterSurah.Repeat, player.mode.value.afterSurah)
        }
    }

    @Test
    fun whenTheSurahEndsThePlayerGoesOnAndTheReaderGoesAlong() {
        val store = newStore()
        runBlocking { store.saveSettings(com.example.quran.core.settings.ReadingSettings(afterSurah = AfterSurah.Continue, focusMode = false)) }
        runReader(store) {
            onNodeWithContentDescription("Listen to this surah").performClick()
            assertShown("Ayah 1 of 7 · ", substring = true)

            engine.finish()

            assertShown("2. Al-Baqara")
            assertShown("Ayah 1 of 286 · ", substring = true)
        }
    }

    // The page keeps the route it was opened with while it goes along, so the surah it began at was taken for the one already shown (ReaderVisits.kt).
    @Test
    fun afterGoingAlongTheSurahItBeganAtCanBeOpenedAgain() = runReader {
        onNodeWithContentDescription("Listen to this surah").performClick()
        assertShown("Ayah 1 of 7 · ", substring = true)
        engine.finish()
        assertShown("2. Al-Baqara")
        player.stop()

        onNodeWithText("2. Al-Baqara").performClick()
        onNodeWithContentDescription("Show the surah before").performClick()
        onNodeWithText("Open Al-Faatiha").performClick()

        assertShown("1. Al-Faatiha")
    }

    @Test
    fun eachAyahCanBePlayedSeveralTimesWithAVoiceThatHasOneFilePerAyah() {
        val store = perAyahStore()
        runReader(store) {
            onNodeWithContentDescription("Listen to this surah").performClick()
            assertShown("Ayah 1 of 7 · ", substring = true)
            onNodeWithText("Ayah 1 of 7 · ", substring = true).performClick()
            onNodeWithText("Options").performClick()
            assertShown("Play each ayah")

            // The same choices are offered for a chosen range, so the first of the two "3×" is the one for each ayah.
            onAllNodes(hasText("3×"))[0].performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.repeatEach == RepeatTimes.ThreeTimes }
            assertEquals(3, engine.repeatTimes)
        }
    }

    @Test
    fun aVoiceWithVerifiedTimingsOffersTheExistingRepeatControls() {
        val store = newStore()
        runBlocking { store.saveSettings(com.example.quran.core.settings.ReadingSettings(reciterId = com.example.quran.core.audio.Reciters.RaadAlKurdi.id)) }
        runReader(store) {
            onNodeWithContentDescription("Listen to this surah").performClick()
            assertShown("Ayah 1 of 7 · ", substring = true)
            onNodeWithText("Ayah 1 of 7 · ", substring = true).performClick()
            onNodeWithText("Options").performClick()

            assertShown("Play each ayah")
            assertShown("Play a range, a page or a juz")
        }
    }
}
