package com.example.quran.core.design.components.loading

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.navigation.HomePage
import com.example.quran.navigation.Welcome
import com.example.quran.testing.ReadingText
import kotlinx.coroutines.CompletableDeferred
import okio.FileSystem
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The first start with no Quran text on the phone (First run: Project_Manag/Docs/First_Run): the bar of the loader on the home with its three steps, the thanks when the Quran is ready, the reason of a stop
 * with the one thing to do, and the welcome page that shows nothing of it. The text is the held real files behind a server in memory that a test holds back or makes fail; nothing is typed and nothing goes online.
 */
@OptIn(ExperimentalTestApi::class)
class ReadingLoaderFlowTest : FlowTest() {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val fetcher = FakeFetcher(files, ReadingText.served())
    private val support = DownloadSupport(root.toString(), fetcher)

    @AfterTest
    fun cleanUp() {
        files.deleteRecursively(root, mustExist = false)
    }

    @Test
    fun theTextComesWithItsThreeStepsAndTheBarLeavesWithThanks() {
        val release = CompletableDeferred<Unit>()
        fetcher.beforeAnswer = { release.await() }
        runApp(newStore(), startRoutes = listOf(HomePage), ready = "Overview", downloads = support, textInstalled = false) {
            assertShown("Bismillah")
            assertShown("Downloading Arabic (Quran)")
            assertShown("Downloaded")
            assertShown("Final checks")
            assertShown("Inclusion")

            expectCompletion { release.complete(Unit) }
            // It says so for a moment and then goes: the home has the room back.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Alhamdulillah, Arabic (Quran) is ready to read.").isEmpty() }
            assertMissing("Final checks")
        }
    }

    @Test
    fun aStopSaysWhyAndTryAgainBringsTheText() {
        var offline = true
        fetcher.beforeAnswer = { if (offline) throw DownloadFailure.NoConnection() }
        runApp(newStore(), startRoutes = listOf(HomePage), ready = "Overview", downloads = support, textInstalled = false) {
            assertShown("No connection", substring = true)
            assertShown("Try again")

            offline = false
            expectCompletion { onNodeWithText("Try again").performClick() }
        }
    }

    // Waiting for every animation to idle can miss the brief confirmation entirely.
    private fun SkikoComposeUiTest.expectCompletion(finish: () -> Unit) {
        mainClock.autoAdvance = false
        try {
            finish()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) {
                mainClock.advanceTimeByFrame()
                onAllNodesWithText("Alhamdulillah, Arabic (Quran) is ready to read.").isNotEmpty()
            }
        } finally {
            mainClock.autoAdvance = true
        }
    }

    @Test
    fun theWelcomePageShowsNothingOfItAndTheHomeShowsItAfterSkip() {
        fetcher.beforeAnswer = { CompletableDeferred<Unit>().await() }
        runApp(newStore(), startRoutes = listOf(HomePage, Welcome), ready = "Continue", downloads = support, textInstalled = false) {
            assertMissing("Downloading Arabic (Quran)")
            passLanguage()
            onNodeWithText("Skip").performClick()
            assertShown("Downloading Arabic (Quran)")
        }
    }
}
