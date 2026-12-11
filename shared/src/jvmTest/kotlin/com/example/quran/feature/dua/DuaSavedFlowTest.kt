package com.example.quran.feature.dua

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Saving a dua (block Z-D14 of the duas redesign), through the app: the heart on the bar of a dua, and "Your duas" on the first page, which is there only once something is saved. The rows are made up and their places
 * are only numbers; the two topics carry real ids, because the app draws an emblem for each id and stops on one it does not know. Every title holds "Saved ", so a count of what the page shows needs no other word.
 */
@OptIn(ExperimentalTestApi::class)
class DuaSavedFlowTest : FlowTest() {
    private val file = """
        {"version":2,"categories":[{"id":"essentials","title":"Made up topic"},{"id":"forgiveness-mercy","title":"Another topic"}],"duas":[
            {"id":"one","category":"essentials","title":"Saved one","quran":["2:5-6"]},
            {"id":"two","category":"essentials","title":"Saved two","quran":["2:8"]},
            {"id":"three","category":"forgiveness-mercy","title":"Saved three","quran":["2:10"]},
            {"id":"four","category":"forgiveness-mercy","title":"Saved four","quran":["2:12"]}]}
    """.trimIndent()

    private fun runDuas(route: String, ready: String, flow: SkikoComposeUiTest.() -> Unit) =
        runApp(newStore(), ready = ready, startRoutes = parseStartRoute(route), duasFile = file, flow = flow)

    private fun saved() = runBlocking { personalData.savedDuas().first() }

    // The titles on the page, today's card included: today's dua depends on the day, so a count is what holds on every day.
    private fun SkikoComposeUiTest.titlesShown() = onAllNodesWithText("Saved ", substring = true).size

    @Test
    fun theHeartSavesTheDuaAndASecondTapTakesItOut() = runDuas("duas:essentials:one", ready = "Saved one") {
        assertDescribed("Save this dua")
        onNodeWithContentDescription("Save this dua").performClick()

        assertDescribed("Remove from your duas")
        assertEquals(listOf("one"), saved())

        onNodeWithContentDescription("Remove from your duas").performClick()

        assertDescribed("Save this dua")
        assertEquals(emptyList(), saved())
    }

    // Nothing saved, no section; the first dua saved brings it, and a tap on its row opens the dua (the last of the nodes that carry the title: today's card, if it is the same dua, stands before it).
    @Test
    fun theFirstPageShowsYourDuasOnlyOnceOneIsSavedAndTheRowOpensIt() = runDuas("duas", ready = "Search the names of duas") {
        assertShown("Today's dua")
        assertMissing("Your duas")

        runBlocking { personalData.setDuaSaved("three", true) }

        assertShown("Your duas")
        onAllNodes(hasText("Saved three")).onLast().performClick()
        assertShown("Open in the reader")
    }

    @Test
    fun threeSavedDuasShowAtFirstAndShowAllOpensTheRest() {
        // Each save is a millisecond apart, so the order they were saved in is the order they come back in.
        runBlocking { listOf("one", "two", "three", "four").forEach { personalData.setDuaSaved(it, true); Thread.sleep(2) } }
        runDuas("duas", ready = "Search the names of duas") {
            assertShown("Show all 4")
            val atFirst = titlesShown()

            onNodeWithText("Show all 4").performClick()

            assertShown("Show fewer")
            waitUntil(timeoutMillis = 15_000) { titlesShown() == atFirst + 1 }

            onNodeWithText("Show fewer").performClick()
            assertShown("Show all 4")
        }
    }

    // A dua of a list that this build does not hold (it came in a backup) is kept for the reader and simply not shown.
    @Test
    fun aSavedDuaThisBuildDoesNotHoldIsKeptAndNotShown() {
        runBlocking { personalData.setDuaSaved("not-in-this-file", true) }
        runDuas("duas", ready = "Search the names of duas") {
            assertShown("Today's dua")
            assertMissing("Your duas")
        }
        assertEquals(listOf("not-in-this-file"), saved())
    }
}
