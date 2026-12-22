package com.example.quran.feature.home

import com.example.quran.core.scene.ScenePicture
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import com.example.quran.FlowTest
import com.example.quran.core.home.HomeSettings
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class HomeExploreTest : FlowTest() {
    private val landscape = HomeSettings(hintSeen = true)
    private fun home() = newStore().also { runBlocking { it.home.save(landscape) } }

    @Test
    fun aHoldOpensTheViewerAndBackRestoresTheSwipe() {
        val store = home()
        runApp(store, ready = "Overview", startRoutes = null) {
            onRoot().performTouchInput { longClick(Offset(centerX, height * .64f)) }
            assertDescribed("Close preview")
            onNodeWithContentDescription("Preview time").performSemanticsAction(SemanticsActions.SetProgress) { it(60f) }
            onRoot().performTouchInput { swipeLeft() }
            assertDescribed("Close preview")
            systemBack()
            assertDescribed("Overview")
            assertEquals(landscape, runBlocking { store.home.load() })
            onRoot().performTouchInput { swipeDown() }
            assertShown("Overview")
        }
    }

    @Test
    fun changeFromTheViewerOpensScenesAndBackSkipsTheViewer() {
        val store = home()
        runApp(store, ready = "Overview", startRoutes = null) {
            onRoot().performTouchInput { longClick(Offset(centerX, height * .64f)) }
            onNodeWithContentDescription("Preview time").performSemanticsAction(SemanticsActions.SetProgress) { it(60f) }
            onNodeWithText("Change background").performClick()
            assertShown("Quiet page")
            assertEquals(landscape, runBlocking { store.home.load() })
            onNodeWithContentDescription("Full-screen preview").performClick()
            assertMissing("Change background")
            systemBack()
            onNodeWithText("Quiet page").performScrollTo().performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.home.load() }.picture == ScenePicture.Quiet }
            systemBack()
            assertDescribed("Overview")
            assertNotDescribed("Close preview")
            // A plain background must still offer a way out.
            onRoot().performTouchInput { longClick(Offset(centerX, height * .64f)) }
            assertShown("Quiet page")
            assertNotDescribed("Close preview")
            systemBack()
            assertDescribed("Overview")
        }
    }

    // Three gestures share the bare home (slide, hold, double tap), so one tap and a switched off double tap have to leave it alone.
    @Test
    fun aDoubleTapOpensTheReaderUnlessItIsSwitchedOff() {
        val store = home()
        runApp(store, ready = "Overview", startRoutes = null) {
            onRoot().performTouchInput { click(Offset(centerX, height * .64f)) }
            assertDescribed("Overview")
            mainClock.advanceTimeBy(1_000)
            onRoot().performTouchInput { doubleClick(Offset(centerX, height * .64f)) }
            assertShown("1. Al-Faatiha")
            systemBack()
            assertDescribed("Overview")
        }
        runBlocking { store.home.save(landscape.copy(doubleTapReads = false)) }
        runApp(store, ready = "Overview", startRoutes = null) {
            onRoot().performTouchInput { doubleClick(Offset(centerX, height * .64f)) }
            waitForIdle()
            assertDescribed("Overview")
        }
    }

    @Test
    fun accessibilityCanOpenTheScenePickerDirectly() = runApp(home(), ready = "Overview", startRoutes = null) {
        val action = onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            .fetchSemanticsNode().config[SemanticsActions.CustomActions].single { it.label == "Change background" }
        runOnIdle { action.action() }
        assertShown("Quiet page")
        systemBack()
        assertDescribed("Overview")
    }

    @Test
    fun tappingTheDropOpensAllFeaturesAndBackRestoresTheButton() = runApp(home(), ready = "Overview", startRoutes = null) {
        val drop = onNodeWithContentDescription("Overview")
        drop.assertHasClickAction().assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
        drop.performTouchInput { click() }
        assertShown("All surahs")
        systemBack()
        assertDescribed("Overview")
        assertMissing("All surahs")
    }

    @Test
    fun aHoldOnAButtonStillBelongsToTheButton() = runApp(home(), ready = "Overview", startRoutes = null) {
        onNodeWithContentDescription("Overview").performTouchInput { longClick() }
        assertNotDescribed("Close preview")
        assertShown("Overview")
    }

    @Test
    fun theViewerIsAlsoAvailableWithoutHolding() = runApp(home(), ready = "Overview", startRoutes = null) {
        val action = onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            .fetchSemanticsNode().config[SemanticsActions.CustomActions].single { it.label == "Explore background" }
        runOnIdle { action.action() }
        onNodeWithContentDescription("Close preview").performClick()
        assertDescribed("Overview")
    }
}
