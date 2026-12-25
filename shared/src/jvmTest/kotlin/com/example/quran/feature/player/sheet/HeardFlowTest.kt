package com.example.quran.feature.player.sheet

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.audio.spoken.ListenTo
import com.example.quran.core.audio.spoken.SpokenLibrary
import com.example.quran.core.audio.spoken.SpokenPlace
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.audio.spoken.TranslationVoices
import com.example.quran.core.audio.streaming.StreamSource
import com.example.quran.core.model.AyahRef
import com.example.quran.feature.player.sheet.pages.BACK_TO_PLAYER
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking

/** The way from the player to another language and back: the line under the reciter, the page behind it, what is heard at once and what is kept. */
@OptIn(ExperimentalTestApi::class)
class HeardFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()
    private val readings = object : SpokenLibrary {
        override fun isReady(voice: TranslationVoice) = true
        override suspend fun prepare(voice: TranslationVoice) = error("Already there")
        override fun placeOf(voice: TranslationVoice, ref: AyahRef) = SpokenPlace(StreamSource("https://cdn.islamic.network/${voice.id}/$ref.mp3", null, 1), null, path = "Spoken/${voice.id}/$ref.mp3")
    }
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2)), spoken = readings)

    @Test
    fun aLanguageIsChosenInThePlayerHeardAtOnceAndKept() {
        val store = perAyahStore()
        runApp(store, ready = "1. Al-Faatiha", startRoutes = parseStartRoute("reader:1:1"), player = player) {
            onNodeWithContentDescription("Listen to this surah").performClick()
            assertShown("Ayah 1 of 7 · ", substring = true)
            onNodeWithText("Ayah 1 of 7 · ", substring = true).performClick()
            assertShown("Hear a translation")
            onNodeWithText("Hear a translation").performClick()
            // Only the few at hand are buttons; every language is in the list, found by its own name too.
            onNodeWithText("All ${TranslationVoices.all.size} languages").performClick()
            assertShown("Vietnamese")
            onNodeWithContentDescription("Language or reader").performTextInput("deutsch")
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Vietnamese").isEmpty() }
            onNodeWithText("German").performClick()
            assertShown("What you hear")
            assertShown("Deutsch")

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { engine.items.size == 14 }
            assertEquals("Shaykh Neil Bin Radhan · German", engine.items[1].subtitle)

            onNodeWithText("Shaykh Neil Bin Radhan").assertIsOn()
            onNodeWithText("Arabic").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { engine.items.size == 7 }
            // The last voice that is on hands over to the other, so there is never silence and never a dead switch.
            onNodeWithText("Shaykh Neil Bin Radhan").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { engine.items.none { "German" in it.subtitle } }
            onNodeWithText("Arabic").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { engine.items.size == 7 && engine.items.all { "German" in it.subtitle } }
            onNodeWithContentDescription(BACK_TO_PLAYER).performClick()
            assertShown("Shaykh Neil Bin Radhan")
            assertEquals(TranslationVoices.German, (player.state.value as PlayerState.Playing).heard.translation)
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.let { it.listenTo == ListenTo.Translation && it.translationVoiceId == "de.radhan" && it.usedVoiceIds.first() == "de.radhan" } }
        }
    }
}
