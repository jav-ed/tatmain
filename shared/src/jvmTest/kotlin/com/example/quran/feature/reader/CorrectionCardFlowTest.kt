package com.example.quran.feature.reader

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import com.example.quran.FlowTest
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.typography.quranTypography
import androidx.compose.ui.text.font.FontFamily
import com.example.quran.core.design.typography.TranslationFace
import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.settings.createSettingsStore
import com.example.quran.core.translations.list.TranslationList
import com.example.quran.core.translations.updates.TranslationUpdates
import com.example.quran.core.updates.Updates
import com.example.quran.feature.reader.correction.CorrectionCard
import com.example.quran.feature.reader.correction.CorrectionSource
import com.example.quran.feature.reader.correction.rememberReaderCorrection
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import java.util.concurrent.Executors
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The good end of the card in the reader, from the offer to "You have the latest version". Neither the pictures nor the emulator can show it, because no publisher has a newer version yet.
 * The files are made up and hold no translation.
 */
@OptIn(ExperimentalTestApi::class)
class CorrectionCardFlowTest : FlowTest() {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val url = "https://tanzil.net/trans/en.probe"
    private val old = text("July 30, 2012", "probe")
    private val new = text("December 1, 2026", "a longer probe")
    private val served = mutableMapOf(url to old)
    private val fetcher = FakeFetcher(files, served)
    private val main = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + main)

    private fun text(version: String, words: String) = "1|1|$words\n\n#  Last Update: $version\n".encodeToByteArray()

    private fun list(release: Int, version: String, file: ByteArray) = TranslationList.parse(
        "release|$release\ntranslation|en.probe|English|Probe|Nobody|$version|${file.size}|$url\nmistake|en.probe|July 30, 2012|cut|2:140|\n",
    )

    @AfterTest
    fun cleanUp() {
        runBlocking { scope.coroutineContext[Job]!!.cancelAndJoin() }
        main.close()
        files.deleteRecursively(root, mustExist = false)
    }

    @Test
    fun theCardStaysWhileTheNewVersionIsOnItsWayAndEndsWithTheLatestVersion() {
        val store = DownloadStore(root)
        runBlocking { PackInstaller(fetcher, store, files).install(list(1, "July 30, 2012", old).packs.single()) {} }
        val after = list(2, "December 1, 2026", new)
        val center = DownloadCenter(after.packs, PackInstaller(fetcher, store, files), store, scope)
        val closed = createSettingsStore((root / "settings.preferences_pb").toString()).closedUpdates
        val updates = Updates(listOf(TranslationUpdates(after, center, store, scope)), scope, closed, center::update)
        val source = CorrectionSource(updates, center.states) { center.pack(it).bytes }
        served[url] = new
        val mayArrive = CompletableDeferred<Unit>()
        fetcher.beforeAnswer = { mayArrive.await() }

        runSkikoComposeUiTest {
            setContent { QuranTheme(AppTheme.Light, quranTypography(FontFamily.Default, 32f, 17f, TranslationFace.Default)) { CorrectionCard(rememberReaderCorrection(source, listOf("en.probe")), visible = true) } }
            waitFor("Your translation was corrected")
            onNodeWithText("Get the latest version").performClick()
            waitFor("The latest version is coming")
            // Longer than the card waits before it lets go of a download that was stopped: this one runs, so the card stays.
            mainClock.advanceTimeBy(4_000)
            assertShown("The latest version is coming")
            mayArrive.complete(Unit)
            waitFor("You have the latest version")
            mainClock.advanceTimeBy(7_000)
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithText("You have the latest version").isEmpty() }
            assertMissing("Your translation was corrected")
        }
    }

    private fun SkikoComposeUiTest.waitFor(words: String) = waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(words).isNotEmpty() }
}
