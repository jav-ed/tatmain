package com.example.quran.feature.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import com.example.quran.FlowTest
import com.example.quran.core.home.HomeSettings
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class HomeExploreTest : FlowTest() {
    private val landscape = HomeSettings(hintSeen = true)
    private fun home() = newStore().also { runBlocking { it.home.save(landscape) } }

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
}
