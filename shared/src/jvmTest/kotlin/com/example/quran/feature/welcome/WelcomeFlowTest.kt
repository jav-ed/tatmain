package com.example.quran.feature.welcome

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.audio.Reciters
import com.example.quran.core.model.AyahRef
import com.example.quran.core.settings.DEFAULT_RECITER_ID
import com.example.quran.core.settings.SettingsStore
import com.example.quran.feature.settings.about.news.EARLY_RELEASE
import com.example.quran.core.language.InterfaceLanguages
import com.example.quran.core.language.words.InterfaceLanguage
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
        runApp(store, reducedMotion = true, ready = "Continue", startRoutes = null) {
            assertMissing("Report a bug on GitHub")
            assertMissing("Start reading")
            passLanguage()
            check()
        }
    }

    @Test
    fun theVeryFirstLaunchShowsTheWelcomeWithTheBismillahAsImported() {
        val store = newStore(firstRun = true)
        firstLaunch(store) {
            assertShown("Skip")
            assertDescribed("Tatmain")
            assertShown("Our reflection")
            assertNotDescribed("Pause animation")
            onNodeWithText("Continue").performClick()
            assertShown("Assalamu alaikum")
            assertShown("Start reading")
            if (EARLY_RELEASE) {
                onNodeWithText("About this release").performScrollTo().performClick()
                assertShown("Report a bug on GitHub")
                onNodeWithText("Close").performClick()
                assertShown("Reading preferences")
                onNodeWithText("About this release").performScrollTo().performClick()
                onNodeWithText("Open Feedback").performScrollTo().performClick()
                assertShown("Write to us")
                onNodeWithContentDescription("Back").performClick()
                assertShown("Reading preferences")
                assertMissing("Open Feedback")
            }
            // The Bismillah is the imported text of 1:1, read from the file here, nothing is typed.
            val imported = File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-uthmani.txt").readLines(Charsets.UTF_8)
            val bismillah = imported.first { it.startsWith("1|1|") }.substringAfter("1|1|")
            assertTrue(onAllNodesWithText(bismillah).isNotEmpty(), "the page does not show the imported text of 1:1")
        }
    }

    @Test
    fun aGermanPhoneIsOfferedGermanAndTheGermanTranslation() {
        val store = newStore(firstRun = true)
        val before = InterfaceLanguages.phoneTag
        InterfaceLanguages.phoneTag = "de"
        try {
            runApp(store, reducedMotion = true, ready = "Weiter", startRoutes = null) {
                assertShown("Die Sprache deines Telefons")
                waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.translationId?.substringBefore('.') == "de" }
            }
        } finally {
            InterfaceLanguages.phoneTag = before
        }
    }

    @Test
    fun theLanguageChosenFirstIsSpokenAtOnceAndKept() {
        val store = newStore(firstRun = true)
        runApp(store, reducedMotion = true, ready = "Continue", startRoutes = null) {
            onNodeWithText("Deutsch").performClick()
            assertShown("Wähle deine Sprache")
            onNodeWithText("Weiter").performClick()
            assertShown("Überspringen")
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.interfaceLanguage == InterfaceLanguage.German }
            assertEquals("de", runBlocking { store.load() }.settings.translationId?.substringBefore('.'), "the translation comes along with the language")
        }
    }

    @Test
    fun skippingGoesToTheHomeAtOnceAndChangesNothing() {
        val store = newStore(firstRun = true)
        firstLaunch(store) {
            onNodeWithText("Skip").performClick()
            // The home has the corner button that opens the page of all features: the welcome page is known by its Skip.
            assertDescribed("Overview")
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
            // The voices are on the page of the reciters: the row opens it, a tap on a face takes the voice, and Back returns to the welcome.
            onNodeWithText("Continue").performClick()
            assertShown("Reading preferences")
            systemBack()
            assertShown("Continue")
            onNodeWithText("Continue").performClick()
            assertShown(Reciters.byId(DEFAULT_RECITER_ID).name)
            onNodeWithText("Reciter").performScrollTo().performClick()
            onNodeWithText(Reciters.Husary.name).performClick()
            onNodeWithContentDescription("Back").performClick()
            assertShown("Start reading")
            onNodeWithText("Translation language").performScrollTo().performClick()
            onNodeWithText("Arabic only").performClick()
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
            assertDescribed("Overview")
        }
        runApp(store, ready = "Overview", startRoutes = null) {
            assertMissing("Skip")
            assertMissing("Report a bug on GitHub")
            onNodeWithContentDescription("Overview").performClick()
            assertShown("Feedback")
            assertMissing("Early release")
            if (EARLY_RELEASE) {
                onNodeWithText("About this release").performScrollTo().performClick()
                assertShown("Report a bug on GitHub")
                assertShown("Close")
                assertMissing("Continue")
                systemBack()
                assertShown("About this release")
            } else {
                assertMissing("About this release")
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
