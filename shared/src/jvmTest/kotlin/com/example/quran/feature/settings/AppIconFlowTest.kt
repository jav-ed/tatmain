package com.example.quran.feature.settings

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.quran.FlowTest
import com.example.quran.core.settings.AppIcon
import com.example.quran.core.settings.AppIcons
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AppIconFlowTest : FlowTest() {
    private class Phone : AppIcons {
        var icon = AppIcon.WaterDrop
        var refusal: String? = null
        override fun current() = icon
        override suspend fun apply(icon: AppIcon): String? {
            if (refusal == null) this.icon = icon
            return refusal
        }
    }

    @Test
    fun choosingIsOnlyAPreviewUntilConfirmedAndBackCancels() {
        val phone = Phone()
        runApp(newStore(), ready = "Settings", startRoutes = parseStartRoute("settings:topics"), appIcons = phone) {
            onNode(hasSetTextAction() and hasContentDescription("Search settings")).performTextInput("classic")
            assertShown("Water drop")
            onNodeWithText("App icon").performClick()
            onNodeWithText("Classic").performClick()
            assertShown("Use Classic")
            systemBack()
            assertEquals(AppIcon.WaterDrop, phone.icon)
            assertMissing("Use Classic")
            onNodeWithText("App icon").performClick()
            assertShown("Done")
            onNodeWithText("Classic").performClick()
            onNodeWithText("Use Classic").performClick()
            waitForIdle()
            assertEquals(AppIcon.Classic, phone.icon)
            assertMissing("Water drop")
            onNodeWithText("App icon").performClick()
            onNodeWithText("Water drop").performClick()
            onNodeWithText("Use Water drop").performClick()
            waitForIdle()
            assertEquals(AppIcon.WaterDrop, phone.icon)
            assertMissing("Use Water drop")
        }
    }

    @Test
    fun refusalKeepsTheOriginalAndAnUnsupportedDeviceHasNoRow() {
        val phone = Phone().apply { refusal = "The phone declined the change" }
        runApp(newStore(), ready = "Settings", startRoutes = parseStartRoute("settings:topics"), appIcons = phone) {
            onNode(hasSetTextAction() and hasContentDescription("Search settings")).performTextInput("icon")
            onNodeWithText("App icon").performClick()
            onNodeWithText("Classic").performClick()
            onNodeWithText("Use Classic").performClick()
            assertShown("The phone declined the change")
            assertEquals(AppIcon.WaterDrop, phone.icon)
        }
        runApp(newStore(), ready = "Settings", startRoutes = parseStartRoute("settings:topics")) {
            assertMissing("App icon")
        }
    }
}
