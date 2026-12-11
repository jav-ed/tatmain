package com.example.quran.core.design.motion

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The rows below a row that is taken away glide up to close the gap, or close it at once when the device asks for less motion. The fade of the
 * removed row itself cannot be seen here: the list draws it from a snapshot without a composed node, so the film strip tool is the way to watch it.
 */
@OptIn(ExperimentalTestApi::class)
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class RowMotionTest {
    private val rows = mutableStateListOf("a", "b", "c", "d")

    private fun SkikoComposeUiTest.show(reduceMotion: Boolean) {
        mainClock.autoAdvance = false
        setContent {
            CompositionLocalProvider(LocalSystemReducesMotion provides reduceMotion) {
                LazyColumn(Modifier.fillMaxWidth().height(400.dp)) {
                    items(rows.toList(), key = { it }) { row -> Box(rowMotion().fillMaxWidth().height(100.dp).testTag(row)) }
                }
            }
        }
        mainClock.advanceTimeByFrame()
    }

    private fun SkikoComposeUiTest.top(row: String) = onNodeWithTag(row).getBoundsInRoot().top.value
    private fun SkikoComposeUiTest.exists(row: String) = onAllNodesWithTagCount(row) > 0
    private fun SkikoComposeUiTest.onAllNodesWithTagCount(row: String) = onAllNodes(androidx.compose.ui.test.hasTestTag(row)).fetchSemanticsNodes().size
    private fun SkikoComposeUiTest.frames(count: Int) = repeat(count) { mainClock.advanceTimeByFrame() }

    @Test
    fun aRemovedRowFadesAndTheRowsBelowGlideUp() = runSkikoComposeUiTest(size = Size(200f, 400f), density = Density(1f)) {
        rows.setAll(listOf("a", "b", "c", "d"))
        show(reduceMotion = false)
        assertEquals(200f, top("c"))

        rows.remove("b")
        frames(4)
        val gliding = top("c")
        assertTrue(gliding > 100f && gliding < 200f, "The row below did not glide up (at $gliding of 200 to 100)")

        mainClock.advanceTimeBy(1_000)
        assertEquals(100f, top("c"), "The row below did not arrive")
        assertEquals(false, exists("b"), "The removed row stayed")
    }

    @Test
    fun withLessMotionTheGapClosesAtOnce() = runSkikoComposeUiTest(size = Size(200f, 400f), density = Density(1f)) {
        rows.setAll(listOf("a", "b", "c", "d"))
        show(reduceMotion = true)

        rows.remove("b")
        frames(2)
        assertEquals(false, exists("b"), "The removed row was still there")
        assertEquals(100f, top("c"), "The row below did not close the gap at once")
    }

    private fun <T> androidx.compose.runtime.snapshots.SnapshotStateList<T>.setAll(items: List<T>) {
        clear()
        addAll(items)
    }
}
