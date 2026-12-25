package com.example.quran.feature.reader.actions

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

/**
 * "Listen from here" for a voice that cannot start at an ayah (Raad Al-Kurdi has no times for surah 100, so it plays whole): the bar after a tap and the sheet after a hold say so before the tap, and
 * never offer what ends at the beginning of the surah or in a refusal. The same voice still starts at an ayah in a surah whose times fit (99).
 */
@OptIn(ExperimentalTestApi::class)
class ListenFromHereFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(100)))

    private fun runAt(route: String, flow: SkikoComposeUiTest.() -> Unit) {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(reciterId = Reciters.RaadAlKurdi.id)) }
        runApp(store, ready = "Listen to this surah", startRoutes = parseStartRoute(route), player = player, flow = flow)
    }

    // The first ayah in view: the rows of the list are the nodes that can be held.
    private fun SkikoComposeUiTest.firstAyah() = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[0]

    @Test
    fun theSameVoiceStartsAtAnAyahWhereItsTimesFit() = runAt("reader:99:1") {
        firstAyah().performClick()

        assertShown("Listen from here")
        assertMissing("This recording cannot start at an ayah")
        assertMissing("Listen from the start")
    }
}
