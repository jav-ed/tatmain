package com.example.quran.feature.surahsheet

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test
import kotlin.test.assertTrue

/** "Go to a surah" from the name of the surah in the reader (the door from the player is in PlayerSheetFlowTest). */
@OptIn(ExperimentalTestApi::class)
class SurahSheetFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2, 3)))

    @Test
    fun fromTheReaderASurahIsShownThenOpenedToReadAndNothingPlays() = runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), player = player) {
        onNodeWithText("2. Al-Baqara").performClick()
        assertShown("You are reading 2. Al-Baqara, revealed in Madinah")

        // A round button only shows the next surah; the quiet button goes back to this one.
        onNodeWithContentDescription("Show the surah after").performClick()
        assertShown("Open Aal-i-Imraan")
        onNodeWithText("Stay on Al-Baqara").performClick()
        assertMissing("Open Aal-i-Imraan")

        onNodeWithContentDescription("Show the surah after").performClick()
        onNodeWithText("Open Aal-i-Imraan").performClick()

        assertShown("3. Aal-i-Imraan")
        assertTrue(engine.files.isEmpty())
    }
}
