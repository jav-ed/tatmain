package com.example.quran.feature.home

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.time.JavaZonedClock
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.time.Instant

/** The pill remains a glance. A swipe or the expand button opens the page in one step. */
@OptIn(ExperimentalTestApi::class)
class HomeSecondSlideFlowTest : FlowTest() {
    private val friday = JavaZonedClock(now = { Instant.parse("2026-10-09T12:30:00Z").epochSeconds })
    private val seen = HomeSettings(hintSeen = true)

    private fun storeWith(home: HomeSettings) = newStore().also { runBlocking { it.home.save(home) } }

    @Test
    fun systemBackFromEachPageReturnsToHomeWithoutAnotherLayer() = runApp(storeWith(seen), ready = "Overview", startRoutes = null, zonedClock = friday) {
        for (way in homeWays()) {
            onRoot().performTouchInput { way.out(this) }
            assertShown(way.marker)
            assertNotDescribed("Open in full screen")
            systemBack()
            assertDescribed("Overview")
            assertMissing(way.marker)
        }
    }
}
