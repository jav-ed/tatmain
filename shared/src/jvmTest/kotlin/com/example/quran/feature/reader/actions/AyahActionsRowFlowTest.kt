package com.example.quran.feature.reader.actions

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test
import kotlinx.coroutines.runBlocking

/** What a tap on an ayah offers, in the ayah's own card (feature R14): the words, that one card holds them at a time, and what each word does. */
@OptIn(ExperimentalTestApi::class)
class AyahActionsRowFlowTest : FlowTest() {
    private fun SkikoComposeUiTest.ayah(index: Int) = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[index]

    private fun runReader(flow: SkikoComposeUiTest.() -> Unit) = runApp(newStore(), ready = "1. Al-Faatiha", startRoutes = parseStartRoute("reader:1:1"), flow = flow)

    @Test
    fun saveSavesTheAyahAndSaysSoAndTheRowStaysOpen() = runReader {
        ayah(0).performClick()
        onNodeWithText("Save").performClick()

        assertShown("Saved")
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { personalData.savedPassages() } == setOf(SavedPassage(AyahRef(1, 1))) }
        assertShown("Listen from here")
    }

    @Test
    fun listenFromHereStartsTheRecitationAndClosesTheRow() = runReader {
        ayah(0).performClick()
        onNodeWithText("Listen from here").performClick()

        assertShown("Ayah 1 of 7 · ", substring = true)
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodes(hasText("Listen from here")).fetchSemanticsNodes().isEmpty() }
    }
}
