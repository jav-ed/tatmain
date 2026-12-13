package com.example.quran.feature.reader.actions

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test

/** What a tap on an ayah offers, in the ayah's own card (feature R14): the words, that one card holds them at a time, and what each word does. */
@OptIn(ExperimentalTestApi::class)
class AyahActionsRowFlowTest : FlowTest() {
    private fun SkikoComposeUiTest.ayah(index: Int) = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[index]

    private fun runReader(flow: SkikoComposeUiTest.() -> Unit) = runApp(newStore(), ready = "1. Al-Faatiha", startRoutes = parseStartRoute("reader:1:1"), flow = flow)

    @Test
    fun aTapOpensTheThreeWordsInTheCardAndASecondTapOnItClosesThem() = runReader {
        assertMissing("Listen from here")

        ayah(0).performClick()
        assertShown("Listen from here")
        assertShown("Save")
        assertShown("More")

        ayah(0).performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodes(hasText("Listen from here")).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun backClosesTheActionsAndKeepsTheReaderOpen() = runReader {
        ayah(0).performClick()
        assertShown("Listen from here")
        systemBack()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Listen from here").isEmpty() }
        assertShown("1. Al-Faatiha")
    }

    @Test
    fun tappingAnotherAyahMovesTheRowToItsCard() = runReader {
        ayah(0).performClick()
        assertShown("Listen from here")

        ayah(1).performClick()
        // The first card shuts as the second opens, so one set of words is on the page at any time.
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodes(hasText("Listen from here")).fetchSemanticsNodes().size == 1 }
    }

    @Test
    fun saveSavesTheAyahAndSaysSoAndTheRowStaysOpen() = runReader {
        ayah(0).performClick()
        onNodeWithText("Save").performClick()

        assertShown("Saved")
        assertShown("Listen from here")
    }

    @Test
    fun listenFromHereStartsTheRecitationAndClosesTheRow() = runReader {
        ayah(0).performClick()
        onNodeWithText("Listen from here").performClick()

        assertShown("Ayah 1 of 7 · ", substring = true)
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodes(hasText("Listen from here")).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun moreOpensTheSheetOfTheAyahAndClosesTheRow() = runReader {
        ayah(0).performClick()
        onNodeWithText("More").performClick()

        assertDescribed("Listen from this ayah")
        assertMissing("Listen from here")
    }
}
