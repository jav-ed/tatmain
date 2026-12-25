package com.example.quran.feature.reader.marks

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
import com.example.quran.core.model.AyahRef
import com.example.quran.core.personal.HighlightColor
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Marking an ayah with a soft colour (feature P5): picked in the actions of an ayah, kept in the reader's database, shown on the ayah
 * and taken away by the same chip. The checks look at the database and at what a screen reader would hear, never at Quran text.
 */
@OptIn(ExperimentalTestApi::class)
class HighlightFlowTest : FlowTest() {
    private fun marks() = runBlocking { personalData.highlights().first() }

    private fun SkikoComposeUiTest.markedAs(color: String) =
        onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Highlighted $color")).fetchSemanticsNodes()

    // The first ayah in view is the one the reader opened at.
    private fun SkikoComposeUiTest.holdFirstAyah() {
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[0].performTouchInput { longClick() }
        assertShown("Ayah 34")
    }

    @Test
    fun aColourPickedInTheActionsMarksTheAyahAndIsKept() = runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
        assertEquals(0, markedAs("gold").size)
        holdFirstAyah()

        onNodeWithContentDescription("Highlight gold").performClick()

        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { marks()[AyahRef(2, 34)] == HighlightColor.Gold }
        // The sheet closes and the ayah says its colour.
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { markedAs("gold").size == 1 }
        assertEquals(0, onAllNodesWithText("Ayah 34").size)
    }
}
