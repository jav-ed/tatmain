package com.example.quran.feature.home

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
        runApp(store, ready = "All features", startRoutes = null) {
            onRoot().performTouchInput { longClick(Offset(centerX, height * .64f)) }
            assertDescribed("Close preview")
            onNodeWithContentDescription("Preview time").performSemanticsAction(SemanticsActions.SetProgress) { it(60f) }
            onRoot().performTouchInput { swipeLeft() }
            assertDescribed("Close preview")
            systemBack()
            assertDescribed("All features")
            assertEquals(landscape, runBlocking { store.home.load() })
            onRoot().performTouchInput { swipeDown() }
            assertShown("All features")
        }
    }

    @Test
    fun tappingTheDropOpensAllFeaturesAndBackRestoresTheButton() = runApp(home(), ready = "All features", startRoutes = null) {
        val drop = onNodeWithContentDescription("All features")
        drop.assertHasClickAction().assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
        drop.performTouchInput { click() }
        assertShown("All surahs")
        systemBack()
        assertDescribed("All features")
        assertMissing("All surahs")
    }

    @Test
    fun aHoldOnAButtonStillBelongsToTheButton() = runApp(home(), ready = "All features", startRoutes = null) {
        onNodeWithContentDescription("All features").performTouchInput { longClick() }
        assertNotDescribed("Close preview")
        assertShown("All features")
    }

    @Test
    fun theViewerIsAlsoAvailableWithoutHolding() = runApp(home(), ready = "All features", startRoutes = null) {
        val action = onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            .fetchSemanticsNode().config[SemanticsActions.CustomActions].single { it.label == "Explore background" }
        runOnIdle { action.action() }
        onNodeWithContentDescription("Close preview").performClick()
        assertDescribed("All features")
    }
}
