package com.example.quran.feature.downloads

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.quran.FlowTest
import com.example.quran.core.data.TranslationParser
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.model.AyahRef
import com.example.quran.navigation.parseStartRoute
import com.example.quran.testing.AssetFiles
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The downloads as a reader goes through them: the ask, the scene, the thanks, using what arrived and taking it away again, on the real app
 * with our own copy of the Tanzil files standing in for the network. The words checked are our own, and the text of the translation that is shown is
 * taken from the file that arrived, never typed here.
 */
@OptIn(ExperimentalTestApi::class)
class DownloadsFlowTest : FlowTest() {
    @Test
    fun theLanguageSheetWaitsForConsentAndAnExplicitChoice() {
        val store = newStore()
        runApp(store, startRoutes = parseStartRoute("settings"), ready = "How you read", downloads = support, reducedMotion = true) {
            onNodeWithText("Translation language").performClick()
            onNodeWithContentDescription("Language or translator").performTextInput("Ahmeti")
            onNodeWithText("Albanian").performClick()
            onNodeWithText("Sherif Ahmeti").performClick()
            assertShown("Get it")
            assertEquals(false, File(root.toString(), "Downloads/translations/$id.txt").exists())
            systemBack()
            assertShown("Available to download")
            onNodeWithText("Sherif Ahmeti").performClick()
            onNodeWithText("Get it").performClick()
            assertShown("Use this translation")
            assertEquals("en.sahih", runBlocking { store.load() }.settings.translationId)
            onNodeWithText("Use this translation").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.translationId == id }
            assertShown("Albanian · Sherif Ahmeti")
        }
    }

    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()

    // The translation the tests get: one the build does not carry, so the app has nothing of it until it arrives.
    private val id = "sq.ahmeti"
    private val served = mutableMapOf("https://tanzil.net/trans/$id" to AssetFiles.file("Translations/Tanzil/$id.txt").readBytes())
    private val fetcher = FakeFetcher(files, served)
    private val support = DownloadSupport(root.toString(), fetcher)

    @AfterTest
    fun cleanUp() {
        files.deleteRecursively(root, mustExist = false)
    }

    private fun SkikoComposeUiTest.openTranslations() {
        onNodeWithContentDescription("Name, translator or language").performTextInput("Ahmeti")
    }

    @Test
    fun hubShowsTheCatalogueAfterTheBackgroundInventoryAndOpensItsKinds() {
        runApp(newStore(), startRoutes = parseStartRoute("downloads"), ready = "Downloads", downloads = support) {
            assertShown("Recitations")
            assertShown("included with Tatmain", substring = true)
            onNodeWithText("Translations").performScrollTo().performClick()
            assertDescribed("Name, translator or language")
        }
    }

    @Test
    fun aPlatformThatCannotDownloadHasNoDownloadsInItsSettings() = runApp(newStore()) {
        openSettingsFromAllSurahs()
        assertShown("Sources and credits")
        assertMissing("Downloads")
    }

    @Test
    fun aTranslationIsAskedForDownloadedThankedForAndReadWith() {
        val store = newStore()
        runApp(store, startRoutes = parseStartRoute("downloads:translations"), ready = "Translations", downloads = support) {
            openTranslations()
            onNodeWithText("Get").performClick()

            // The ask: the size and the source first, the terms in one line and the long text only after a tap.
            assertShown("Free for non-commercial use, credit the translator")
            assertMissing("Tanzil provides its translations for non-commercial purposes only.", substring = true)
            onNodeWithText("Read more").performClick()
            assertShown("Tanzil provides its translations for non-commercial purposes only.", substring = true)
            onNodeWithText("Get it").performClick()

            // The end of the story: alhamdulillah, the source said plainly, the thanks and the du'a.
            assertShown("Alhamdulillah, it is installed.")
            assertShown("JazakAllahu khairan, Tanzil. May Ar-Rahman accept from them and reward them in this life and the next.")
            assertShown("These files come from tanzil.net", substring = true)
            // The thanks follows the alhamdulillah at once, and the facts come after it.
            val thanksTop = onNodeWithText("JazakAllahu khairan, Tanzil. May Ar-Rahman accept from them and reward them in this life and the next.", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
            // The sheet merges its texts into one node, so the two are looked up in the tree before the merge.
            val sourceTop = onNodeWithText("These files come from tanzil.net", substring = true, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
            assertTrue(thanksTop < sourceTop, "The thanks ($thanksTop) is not above the source line ($sourceTop)")
            assertTrue(File(root.toString(), "Downloads/translations/$id.txt").exists())

            // The translation is a choice now, and the reader reads with it.
            onNodeWithText("Read with it").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.translationId == id }
        }
    }

    @Test
    fun aDownloadThatIsDoneGivesOneLightTick() {
        val haptics = com.example.quran.core.design.feedback.RecordingHaptics()
        runApp(newStore(), startRoutes = parseStartRoute("downloads:translations"), ready = "Translations", downloads = support, haptic = haptics) {
            openTranslations()
            onNodeWithText("Get").performClick()
            onNodeWithText("Get it").performClick()
            assertShown("Alhamdulillah, it is installed.")
            assertEquals(listOf(androidx.compose.ui.hapticfeedback.HapticFeedbackType.Confirm), haptics.given)
        }
    }

    @Test
    fun theReaderShowsTheTextOfTheFileThatArrived() {
        val store = newStore()
        runApp(store, startRoutes = parseStartRoute("downloads:translations"), ready = "Translations", downloads = support) {
            openTranslations()
            onNodeWithText("Get").performClick()
            onNodeWithText("Get it").performClick()
            onNodeWithText("Read with it").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.translationId == id }

            // The first ayah of the translation, from the file we served, is on screen in the reader: what is shown is what arrived.
            val first = TranslationParser.parse(id, AssetFiles.file("Translations/Tanzil/$id.txt").readText()).passages.ayah(AyahRef(1, 2))
            onNodeWithContentDescription("Back").performClick()
            onNodeWithContentDescription("Back").performClick()
            onNodeWithContentDescription("Back").performClick()
            onNodeWithText("Al-Faatiha").performClick()
            assertShown(first)
        }
    }

    @Test
    fun noConnectionSaysSoWithoutCheeringAndTryingAgainWorks() {
        fetcher.beforeAnswer = { throw DownloadFailure.NoConnection() }
        runApp(newStore(), startRoutes = parseStartRoute("downloads:translations"), ready = "Translations", downloads = support) {
            openTranslations()
            onNodeWithText("Get").performClick()
            onNodeWithText("Get it").performClick()

            assertShown("No connection, so nothing was changed. May Ar-Rahman make it easy for you. Try again when you are online.")
            assertMissing("Alhamdulillah, it is installed.")
            assertEquals(false, File(root.toString(), "Downloads/translations/$id.txt").exists())

            fetcher.beforeAnswer = {}
            // The row says it too, the sheet is the last of the two.
            onAllNodes(hasText("Try again")).onLast().performClick()
            assertShown("Alhamdulillah, it is installed.")
        }
    }

    @Test
    fun aDownloadedTranslationCanBeTakenOffThePhoneAgain() {
        runApp(newStore(), startRoutes = parseStartRoute("downloads:translations"), ready = "Translations", downloads = support) {
            openTranslations()
            onNodeWithText("Get").performClick()
            onNodeWithText("Get it").performClick()
            assertShown("Alhamdulillah, it is installed.")
            onNodeWithText("Done").performClick()

            // Opened again it is the quiet card: where it is, the thanks and the way to remove it, in two steps.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Done").isEmpty() }
            onNodeWithText("Sherif Ahmeti").performClick()
            assertShown("On this phone, ", substring = true)
            assertMissing("Alhamdulillah, it is installed.")
            onNodeWithText("Remove from this phone").performScrollTo().performClick()
            assertShown("Remove it from this phone? You can get it again whenever you like.")
            onNodeWithText("Remove").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { !File(root.toString(), "Downloads/translations/$id.txt").exists() }
        }
    }
}
