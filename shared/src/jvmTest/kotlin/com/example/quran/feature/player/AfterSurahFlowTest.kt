package com.example.quran.feature.player

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.audio.AfterSurah
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.SettingsStore
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

/** What happens after a surah, from the player sheet: the choice is saved, the player goes on by it and the reader goes along. */
@OptIn(ExperimentalTestApi::class)
class AfterSurahFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2, 3)))

    private fun runReader(store: com.example.quran.core.settings.SettingsStore = newStore(), startRoute: String = "reader:1:1", ready: String = "1. Al-Faatiha", flow: androidx.compose.ui.test.SkikoComposeUiTest.() -> Unit) =
        runApp(store, ready = ready, startRoutes = parseStartRoute(startRoute), player = player, flow = flow)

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
}
