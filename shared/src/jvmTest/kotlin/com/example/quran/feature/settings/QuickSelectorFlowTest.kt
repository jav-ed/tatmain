package com.example.quran.feature.settings

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.design.components.controls.seek.selector.CANCEL_TAG
import com.example.quran.core.design.components.controls.seek.selector.SelectorBackground
import com.example.quran.core.design.components.controls.seek.selector.SelectorStyle
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class QuickSelectorFlowTest : FlowTest() {
    @Test
    fun settingsOfferThreeStylesAndThePreviewOnlyChangesItsOwnNumber() {
        val store = newStore()
        assertEquals(SelectorStyle.Horizon, runBlocking { store.load() }.settings.quickSelector.style)
        runApp(store, ready = "Settings", startRoutes = parseStartRoute("settings:topics")) {
            onNodeWithText("Quick ayah selector").performScrollTo().performClick()
            assertShown("Horizon")
            onNodeWithText("Bookmark").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.quickSelector.style == SelectorStyle.Bookmark }
            val sample = onNodeWithTag("Selector sample")
            sample.performTouchInput {
                down(center)
                moveBy(Offset(width * .2f, 0f))
                up()
            }
            assertShown("Ayah 53 of 83")
            sample.performTouchInput {
                down(center)
                moveBy(Offset(-64f, 0f))
                moveTo(Offset(width - 96f, centerY - 350f))
            }
            val cancel = onNodeWithTag(CANCEL_TAG, useUnmergedTree = true)
            waitForIdle()
            cancel.assertExists()
            sample.performTouchInput { up() }
            waitForIdle()
            cancel.assertDoesNotExist()
            assertShown("Ayah 53 of 83")
            onNodeWithContentDescription("Coast").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) {
                runBlocking { store.load() }.settings.quickSelector.background == SelectorBackground.Coast
            }
            onNodeWithText("Dusk").performClick()
            assertShown("Mosque")
            onNodeWithText("Bookmark").performClick()
            assertShown("Coast")
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) {
                runBlocking { store.load() }.settings.quickSelector.style == SelectorStyle.Bookmark
            }
            systemBack()
            assertShown("Bookmark · Coast")
        }
        runApp(store, ready = "Quick ayah selector", startRoutes = parseStartRoute("settings:selector")) {
            assertShown("Coast")
            assertShown(SelectorStyle.Bookmark.guidance, substring = true)
            assertShown("Ayah 37 of 83")
            onNodeWithText("Horizon").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.quickSelector.style == SelectorStyle.Horizon }
        }
    }
}
