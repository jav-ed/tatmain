package com.example.quran.feature.reader.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyListState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The reader follows the recitation by a slow travel of the page, and by one step when the device asks for less motion. */
@OptIn(ExperimentalTestApi::class)
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class FollowScrollTest {
    private lateinit var state: LazyListState
    private lateinit var scope: CoroutineScope

    // Twenty rows of 100 pixels in a window of 400, so four rows are on screen.
    private fun SkikoComposeUiTest.show() {
        mainClock.autoAdvance = false
        setContent {
            state = rememberLazyListState()
            scope = rememberCoroutineScope()
            LazyColumn(Modifier.fillMaxWidth().height(400.dp), state) { items(20) { Box(Modifier.fillMaxWidth().height(100.dp)) } }
        }
        mainClock.advanceTimeByFrame()
    }

    private fun SkikoComposeUiTest.travel(target: Int, reduced: Boolean) {
        scope.launch { state.travelToTop(target, reduced) }
        mainClock.advanceTimeByFrame()
    }

    // How far the list has moved, in pixels.
    private fun offset() = state.firstVisibleItemIndex * 100 + state.firstVisibleItemScrollOffset

    @Test
    fun anItemOnScreenIsReachedByASlowTravel() = runSkikoComposeUiTest(size = Size(200f, 400f), density = Density(1f)) {
        show()
        travel(target = 3, reduced = false)
        mainClock.advanceTimeBy(100)
        assertTrue(offset() in 1 until 300, "The page was not travelling after 100 ms (at ${offset()} of 300)")
        mainClock.advanceTimeBy(1_000)
        assertEquals(300, offset(), "The page did not arrive")
    }

    @Test
    fun theItemRightAfterTheLastOneOnScreenIsReachedTheSameWay() = runSkikoComposeUiTest(size = Size(200f, 400f), density = Density(1f)) {
        show()
        // Item 4 is the first one that is not on screen.
        travel(target = 4, reduced = false)
        mainClock.advanceTimeBy(100)
        assertTrue(offset() in 1 until 400, "The page was not travelling after 100 ms (at ${offset()} of 400)")
        mainClock.advanceTimeBy(1_000)
        assertEquals(400, offset(), "The page did not arrive")
    }

    @Test
    fun withLessMotionThePageIsThereAtOnce() = runSkikoComposeUiTest(size = Size(200f, 400f), density = Density(1f)) {
        show()
        travel(target = 4, reduced = true)
        assertEquals(400, offset())
    }
}
