package com.example.quran.feature.reader.share

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.navigation.parseStartRoute
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 9/10: preserve two distinct imported lines and their scope across the actual preview/export boundary; bound renderer allocations. */
@OptIn(ExperimentalTestApi::class)
class PassageCardFlowTest : FlowTest() {
    private fun SkikoComposeUiTest.ayah(index: Int) = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[index]

    private fun SkikoComposeUiTest.chooseRange() {
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Loading the translation…").isEmpty() }
        ayah(0).performTouchInput { longClick() }
        onNodeWithText("Choose a range from here").performScrollTo().performClick()
    }

    @Test
    fun theWholeRangeIsDrawnFromTheImportAndTheChosenLookIsExported() {
        var exported: Pair<ImageBitmap, String>? = null
        val imported = File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-uthmani.txt").readLines(Charsets.UTF_8)
        val lines = (34..35).associateWith { number -> imported.first { it.startsWith("2|$number|") }.substringAfter("2|$number|") }
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), shareImage = { bitmap, name -> exported = bitmap to name }) {
            chooseRange()
            ayah(1).performClick()
            onNodeWithText("Share").performClick()
            val before = lines.mapValues { (_, line) -> onAllNodesWithText(line).size }
            onNodeWithText("Share as an image").performClick()
            assertShown("Al-Baqara 2:34-35")
            lines.forEach { (number, line) ->
                assertEquals(before.getValue(number) + 1, onAllNodesWithText(line).size, "The card must add the exact imported line at 2:$number")
            }
            onNodeWithText("Paper").performScrollTo().performClick()
            onNodeWithText("Night").performClick()
            // The one action stands at the foot of the sheet, outside what scrolls.
            onNodeWithText("Share the image").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { exported != null }
            assertMissing("Ayat 34 to 35")
        }
        val (image, name) = requireNotNull(exported)
        assertEquals("tatmain-2-34-35.png", name)
        assertEquals(1080, image.width)
        assertTrue(image.height in 1350..MAX_CARD_HEIGHT_PX)
        val first = IntArray(1)
        image.readPixels(first, width = 1, height = 1, stride = 1)
        assertEquals(CardLook.Night.background.toArgb(), first[0], "The exported layer must reflect the final choice")
    }

    @Test
    fun aCountThatFitsStillCannotAllocateAnOversizedImage() {
        var imageRequests = 0
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:1"), shareImage = { _, _ -> imageRequests++ }) {
            chooseRange()
            onNode(hasScrollAction()).performScrollToKey("2:$MAX_CARD_AYAHS")
            onNodeWithTag("reader-ayah-2:$MAX_CARD_AYAHS").performClick()
            assertShown("Ayat 1 to $MAX_CARD_AYAHS")
            onNodeWithText("Share").performClick()
            onNodeWithText("Share as an image").performClick()
            assertShown("Too much for one image")
            assertMissing("Share the image")
        }
        assertEquals(0, imageRequests, "The refused card must never reach the platform's bitmap callback")
    }
}
