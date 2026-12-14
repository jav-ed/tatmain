package com.example.quran.feature.textcheck

import com.example.quran.core.data.FileFault
import com.example.quran.core.data.TextFault
import com.example.quran.feature.settings.about.contact.ContactReason
import com.example.quran.feature.settings.about.contact.contactDraft
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import com.example.quran.FlowTest
import com.example.quran.core.data.ArabicCheck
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
            onNodeWithText("Check Arabic (Quran)").performScrollTo().performClick()
            assertShown("All checks passed.")
            assertShown("Downloaded from Tanzil")
            assertMissing("Arabic text in the Indo-Pak script")
            assertShown("Arabic text in the Indo-Pak script, with its signs")
            assertShown("Surah and page tables")
            assertShown("Translation: English · Saheeh International")
            assertMissing("Do not rely on this text")
        }
    }

    @Test
    fun theStartRouteOpensThePageUnderTheMenu() {
        runApp(newStore(), ready = "Check Arabic (Quran)", startRoutes = parseStartRoute("textcheck")) {
            assertShown("All checks passed.")
        }
    }

    // A copy that was changed after the build has to be said plainly. Nothing in the app can be tampered with here, so the page is given a check that finds a file different.
    @Test
    fun aFileThatDiffersIsSaidPlainlyWithBothFingerprints() {
        val recorded = "a".repeat(64)
        val found = "b".repeat(64)
        val check = TextCheck(ArabicCheck.Broken(FileFault("quran-uthmani.txt", TextFault.WrongCount(114, 4, 6))), listOf(FileCheck("indopak-quranwbw.txt", recorded, found), FileCheck("quran-data.xml", recorded, recorded)))
        var letter: String? = null
        runSkikoComposeUiTest(size = Size(824f, 1784f), density = Density(2f)) {
            setContent {
                QuranTheme(AppTheme.Light, typography = quranTypography(ArabicFont.AmiriQuran.family(), 32f, 17f, translationFace(null))) {
                    TextCheckScreen(translations = emptyList(), check = { check }, onContact = { letter = it }, onBack = {})
                }
            }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("1 of 2 files differ from what the build recorded.").isNotEmpty() }
            onNodeWithText("Do not rely on this text.", substring = true).assertExists()
            assertShown("It did not pass the check.")
            // The page says what it found in plain words, and the exact place goes with the letter, never a word of the file.
            onNodeWithText("Surah 114 has 4 ayat; there should be", substring = true).assertExists()
            onNodeWithText("quran-uthmani.txt", substring = true).assertDoesNotExist()
            onNodeWithText("Contact us").performScrollTo().performClick()
            val report = "quran-uthmani.txt: surah 114 has 4 ayat, the tables of the app say 6\nindopak-quranwbw.txt: differs from what the build recorded"
            assertEquals(report, letter)
            assertTrue(report in contactDraft(ContactReason.Mistake, letter).body)
            assertShown("DIFFERS from the recorded fingerprint")
            assertShown("In the app: $found")
            assertShown("Recorded: $recorded")
            // The file that matches says it with a tick, which a screen reader hears as these words.
            assertDescribed("Matches the recorded fingerprint")
        }
    }
}
