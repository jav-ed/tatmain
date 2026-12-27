package com.example.quran.feature.downloads

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.quran.FlowTest
import com.example.quran.core.data.TranslationParser
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.model.AyahRef
import com.example.quran.navigation.parseStartRoute
import com.example.quran.testing.AssetFiles
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * A translation as a reader gets it: the terms, the thanks, and reading with it, on the real app with our own copy of the Tanzil files standing in for the network. The words checked are our
 * own, and the text that is shown is taken from the file that arrived, never typed here. A lost connection, a stop and a removal are proven in PackInstallerTest and DownloadCenterTest.
 */
@OptIn(ExperimentalTestApi::class)
class DownloadsFlowTest : FlowTest() {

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
    fun theReaderShowsTheTextOfTheFileThatArrived() {
        val store = newStore()
        runApp(store, startRoutes = parseStartRoute("downloads:translations"), ready = "Translations", downloads = support) {
            openTranslations()
            onNodeWithText("Get").performClick()
            assertShown("Free for non-commercial use, credit the translator")
            onNodeWithText("Get it").performClick()
            assertShown("JazakAllahu khairan, Tanzil. May Ar-Rahman accept from them and reward them in this life and the next.")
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
}
