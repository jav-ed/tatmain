package com.example.quran.feature.settings.reading

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.design.typography.ArabicFont
import com.example.quran.core.design.typography.LatinFont
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** The fonts of the menu (R5, R19): the Arabic font, one for the interface and one for translations in Latin script, on one page, kept when chosen. */
@OptIn(ExperimentalTestApi::class)
class FontsFlowTest : FlowTest() {
    @Test
    fun theSettingsNameTheThreeFonts() = runApp(newStore(), startRoutes = parseStartRoute("settings:topics")) {
        // The interface is in Figtree unless the reader chooses another face, a translation in the system font.
        assertShown("Amiri Quran · Figtree · System")
    }

    @Test
    fun theInterfaceAndTheTranslationEachGetTheirOwnChoiceAndItIsKept() {
        val store = newStore()
        runApp(store, startRoutes = parseStartRoute("settings:topics")) {
            onNodeWithText("Fonts").performScrollTo().performClick()
            assertShown("Latin script")

            // One list of faces for both uses: the tab says which it chooses for, and the interface is the one that opens.
            onNodeWithText("Figtree").performClick()
            onNodeWithText("Translation").performClick()
            onNodeWithText("Newsreader").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.translationFont == LatinFont.Newsreader }
        }
        val saved = runBlocking { store.load() }.settings
        assertEquals(LatinFont.Figtree, saved.interfaceFont)
        assertEquals(LatinFont.Newsreader, saved.translationFont)
        assertEquals(ArabicFont.AmiriQuran, saved.arabicFont)
    }

    @Test
    fun aSavedOptionalChoiceNeedsExplicitRecoveryBeforeTheReaderOpens() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(interfaceFont = LatinFont.Newsreader, translationFont = LatinFont.Literata)) }
        runApp(store, ready = "A chosen font is missing", startRoutes = parseStartRoute("settings:topics")) {
            // 9/10: an upgrade cannot silently replace a stored optional face or start a download without consent.
            assertEquals(LatinFont.Literata, runBlocking { store.load() }.settings.translationFont)
            // The page names the problem at once but offers its choices only when the app is open.
            assertShown("Use the system font instead")
            onNodeWithText("Use the system font instead").performClick()
            assertShown("Amiri Quran · Newsreader · System")
            // The page shows the choice at once and the file follows a moment later; the next start reads the file.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.translationFont == LatinFont.System }
        }
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            assertShown("2. Al-Baqara")
        }
    }
}
