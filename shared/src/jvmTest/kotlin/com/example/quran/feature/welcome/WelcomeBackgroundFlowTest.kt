package com.example.quran.feature.welcome

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.design.backdrop.ReaderBackground
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.scene.FIRST_PICTURE
import com.example.quran.core.scene.STARTING_SCENE
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.WELCOME_PICTURES
import com.example.quran.core.settings.SettingsStore
import com.example.quran.testing.ReadingText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The background a new reader gets at the first start: asked for after the Quran text, named on the welcome page, and changed there with one tap. The server is in memory. */
@OptIn(ExperimentalTestApi::class)
class WelcomeBackgroundFlowTest : FlowTest() {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val fetcher = FakeFetcher(files, ReadingText.served())
    private val support = DownloadSupport(root.toString(), fetcher)

    @AfterTest
    fun cleanUp() {
        files.deleteRecursively(root, mustExist = false)
    }

    private fun addressOf(picture: ScenePicture) = checkNotNull(picture.pack).files.first().url
    private fun asked(picture: ScenePicture) = fetcher.requests.any { it.url == addressOf(picture) }
    private fun readingBackground(store: SettingsStore) = runBlocking { store.load() }.settings.background
    private fun homeOf(store: SettingsStore): HomeSettings = runBlocking { store.home.load() }

    private fun choices(store: SettingsStore, textInstalled: Boolean = true, check: SkikoComposeUiTest.() -> Unit) =
        runApp(store, reducedMotion = true, ready = "Continue", startRoutes = null, downloads = support, textInstalled = textInstalled) {
            passLanguage()
            onNodeWithText("Continue").performClick()
            assertShown("Choose your background")
            check()
        }

    @Test
    fun theFirstBackgroundIsAskedForAfterTheTextAndThePageSaysSo() {
        fetcher.beforeAnswer = { url -> if ("/landscapes/" in url) CompletableDeferred<Unit>().await() }
        val store = newStore(firstRun = true)
        choices(store, textInstalled = false) {
            assertShown("${FIRST_PICTURE.label} is downloading", substring = true)
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { asked(FIRST_PICTURE) }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { homeOf(store).picture == FIRST_PICTURE }
            // It stands behind the reading too, until the switch says otherwise, and the way goes on to the preferences.
            assertEquals(ReaderBackground.HomeScene, readingBackground(store))
            onNodeWithText("Behind your reading too").performScrollTo().performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { readingBackground(store) == ReaderBackground.Plain }
            onNodeWithText("Continue").performClick()
            assertShown("Start reading")
        }
        val order = fetcher.requests.map { it.url }
        val text = order.indexOfLast { it in ReadingText.served() }
        assertTrue(text >= 0 && text < order.indexOf(addressOf(FIRST_PICTURE)), "the Quran text comes before the background, but the order was $order")
    }

    @Test
    fun aReaderWhoHadTheAppKeepsTheHomeAndGetsNoDownload() {
        val store = newStore()
        runApp(store, ready = "Overview", startRoutes = null, downloads = support) {
            onNodeWithContentDescription("Overview").performClick()
            assertShown("Feedback")
        }
        assertEquals(STARTING_SCENE.picture, homeOf(store).picture)
        assertEquals(ReaderBackground.Plain, readingBackground(store))
        assertTrue(WELCOME_PICTURES.none(::asked), "no background may be fetched for a reader who had the app")
    }
}
