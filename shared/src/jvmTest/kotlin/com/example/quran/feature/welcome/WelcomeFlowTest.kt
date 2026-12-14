package com.example.quran.feature.welcome

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.audio.Reciters
import com.example.quran.core.model.AyahRef
import com.example.quran.core.settings.DEFAULT_RECITER_ID
import com.example.quran.core.settings.SettingsStore
import com.example.quran.feature.settings.about.news.EARLY_RELEASE
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The first-run page (SD5): shown once on the very first launch, skippable at once, and what is chosen on it is kept. */
@OptIn(ExperimentalTestApi::class)
class WelcomeFlowTest : FlowTest() {
    private fun firstLaunch(store: SettingsStore, check: SkikoComposeUiTest.() -> Unit) {
        runApp(store, ready = if (EARLY_RELEASE) "Continue" else "Start reading", startRoutes = null) {
            if (EARLY_RELEASE) {
                assertShown("Report a bug on GitHub")
                onNodeWithText("Continue").performClick()
                assertShown("Start reading")
            }
            check()
        }
    }

    @Test
    fun theVeryFirstLaunchShowsTheWelcomeWithTheBismillahAsImported() {
        val store = newStore(firstRun = true)
        firstLaunch(store) {
            assertShown("Skip")
            assertShown("Assalamu alaikum")
            // The Bismillah is the imported text of 1:1, read from the file here, nothing is typed.
            val imported = File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-uthmani.txt").readLines(Charsets.UTF_8)
            val bismillah = imported.first { it.startsWith("1|1|") }.substringAfter("1|1|")
            assertTrue(onAllNodesWithText(bismillah).isNotEmpty(), "the page does not show the imported text of 1:1")
        }
    }

    @Test
    fun skippingGoesToTheHomeAtOnceAndChangesNothing() {
        val store = newStore(firstRun = true)
        firstLaunch(store) {
            onNodeWithText("Skip").performClick()
            // The home has the corner button that opens the page of all features: the welcome page is known by its Skip.
            assertDescribed("All features")
            assertMissing("Skip")
        }
        val saved = runBlocking { store.load() }
        assertTrue(saved.welcomed, "the page must be remembered as shown")
        assertNull(saved.lastPosition)
    }

    @Test
    fun theChoicesAreKeptAndTheQuranOpensAtItsBeginning() {
        val store = newStore(firstRun = true)
        firstLaunch(store) {
            // The voices are on the page of the reciters: the row opens it, a voice has a page of its own, and Back twice returns to the welcome.
            assertShown(Reciters.byId(DEFAULT_RECITER_ID).name)
            onNodeWithText("Reciter").performClick()
            onNodeWithText(Reciters.Husary.name).performClick()
            onNodeWithText("Use this reciter").performClick()
            onNodeWithContentDescription("Back").performClick()
            onNodeWithContentDescription("Back").performClick()
            assertShown("Start reading")
            onNodeWithText("None").performClick()
            onNodeWithText("Start reading").performClick()
            // "Start reading" opens the Quran at its first surah, in the place of the welcome page.
            assertShown("1. Al-Faatiha")
            assertMissing("Start reading")
            // The reciter was saved while the pages were crossed, the translation is the last change: wait for both, or the test would look at the file too early.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) {
                val settings = runBlocking { store.load() }.settings
                settings.reciterId == Reciters.Husary.id && settings.translationId == null
            }
        }
        val saved = runBlocking { store.load() }
        assertNull(saved.settings.translationId)
        assertTrue(saved.welcomed)
    }

    @Test
    fun theWelcomeDoesNotComeBackOnTheNextLaunch() {
        val store = newStore(firstRun = true)
        firstLaunch(store) {
            onNodeWithText("Skip").performClick()
            assertDescribed("All features")
        }
        runApp(store, ready = "All features", startRoutes = null) {
            assertMissing("Skip")
            assertMissing("Report a bug on GitHub")
            onNodeWithContentDescription("All features").performClick()
            if (EARLY_RELEASE) {
                assertShown("Early release")
                onNodeWithText("Early release").performClick()
                assertShown("Report a bug on GitHub")
                systemBack()
                assertShown("Early release")
            }
        }
    }

    @Test
    fun aReaderWhoAlreadyReadIsNotWelcomedAsNew() {
        val store = newStore(firstRun = true)
        runBlocking { store.savePosition(AyahRef(2, 34)) }
        runApp(store, ready = "2. Al-Baqara", startRoutes = null) {
            assertMissing("Start reading")
        }
        assertFalse(runBlocking { store.load() }.welcomed, "nothing was shown, so nothing is remembered")
        assertEquals(AyahRef(2, 34), runBlocking { store.load() }.lastPosition)
    }
}
