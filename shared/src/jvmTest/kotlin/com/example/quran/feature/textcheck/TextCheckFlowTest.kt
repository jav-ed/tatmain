package com.example.quran.feature.textcheck

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import com.example.quran.FlowTest
import com.example.quran.core.data.FileCheck
import com.example.quran.core.data.TextCheck
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.ArabicFont
import com.example.quran.core.design.typography.family
import com.example.quran.core.design.typography.quranTypography
import com.example.quran.core.design.typography.translationFace
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test

/** The text check page (SD8): it opens from the menu, reads the files and says that all of them match. Only names are looked at, never Quran text. */
@OptIn(ExperimentalTestApi::class)
class TextCheckFlowTest : FlowTest() {
    @Test
    fun theSettingsOpenAPageThatSaysEveryFileMatches() {
        runApp(newStore()) {
            openSettingsFromAllSurahs()
            onNodeWithText("Check the text").performScrollTo().performClick()
            assertShown("All 9 files match.")
            assertShown("Arabic text")
            assertShown("Arabic text in the Indo-Pak script")
            assertShown("Arabic text in the Indo-Pak script, with its signs")
            assertShown("Surah and page tables")
            assertShown("Translation: English · Saheeh International")
            assertMissing("Do not rely on this text")
        }
    }

    @Test
    fun theStartRouteOpensThePageUnderTheMenu() {
        runApp(newStore(), ready = "Check the text", startRoutes = parseStartRoute("textcheck")) {
            assertShown("All 9 files match.")
        }
    }

    // A copy that was changed after the build has to be said plainly. Nothing in the app can be tampered with here, so the page is given a check that finds a file different.
    @Test
    fun aFileThatDiffersIsSaidPlainlyWithBothFingerprints() {
        val recorded = "a".repeat(64)
        val found = "b".repeat(64)
        val check = TextCheck("Tanzil Quran Text (test)", listOf(FileCheck("quran-uthmani.txt", recorded, found), FileCheck("quran-data.xml", recorded, recorded)))
        runSkikoComposeUiTest(size = Size(824f, 1784f), density = Density(2f)) {
            setContent {
                QuranTheme(colors = AppTheme.Light.colors, typography = quranTypography(ArabicFont.AmiriQuran.family(), 32f, 17f, translationFace(null))) {
                    TextCheckScreen(translations = emptyList(), check = { check }, onBack = {})
                }
            }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("1 of 2 files differ from what the build recorded.").isNotEmpty() }
            assertShown("Do not rely on this text. Tell the owner.")
            assertShown("DIFFERS from the recorded fingerprint")
            assertShown("In the app: $found")
            assertShown("Recorded: $recorded")
            // The file that matches says it with a tick, which a screen reader hears as these words.
            assertDescribed("Matches the recorded fingerprint")
        }
    }
}
