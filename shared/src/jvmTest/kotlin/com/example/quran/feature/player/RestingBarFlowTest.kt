package com.example.quran.feature.player

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.audio.resting.ListeningMemory
import com.example.quran.core.audio.resting.ListeningPlace
import com.example.quran.core.model.AyahRef
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The recitation of the last visit in the bar: it waits, plays from its ayah, and has its menu. Benefit 7, see ListeningMemoryTest. */
@OptIn(ExperimentalTestApi::class)
class RestingBarFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()
    private val store = perAyahStore().also { runBlocking { it.listening.save(ListeningPlace(AyahRef(2, 243))) } }
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2)), memory = ListeningMemory(store.listening))

    @Test
    fun theRecitationOfTheLastVisitWaitsAndPlaysFromItsAyah() = runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), player = player) {
        assertShown("Ayah 243 of 286 · ", substring = true)
        assertEquals(-1, engine.index, "nothing plays or loads before the tap")

        onNodeWithContentDescription("Play").performClick()

        assertDescribed("Pause")
        // The Bismillah of 1:1 leads the queue of this surah, so ayah 243 is the file at 243.
        assertEquals(243, engine.index)
        assertFalse(engine.paused)
    }

    @Test
    fun itsMenuOpensAndItStaysPaused() = runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), player = player) {
        assertShown("Ayah 243 of 286 · ", substring = true)

        onNodeWithText("Ayah 243 of 286 · ", substring = true).performClick()

        assertDescribed("Next ayah")
        assertEquals(243, engine.index)
        assertTrue(engine.paused)
    }
}
