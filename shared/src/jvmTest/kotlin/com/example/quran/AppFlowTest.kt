package com.example.quran

import com.example.quran.feature.surahlist.SURAH_SEARCH_HINT
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performImeAction
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The whole app, headless and with no real input, going through the flows a reader uses. It reads the real
 * imported files (the Gradle build proved them against the manifest first). The checks look at names, numbers
 * and screen titles only, never at Quran text, so a failure cannot print any.
 */
@OptIn(ExperimentalTestApi::class)
class AppFlowTest : FlowTest() {
    @Test
    fun quickJumpOpensTheReaderAtTheTypedPlace() = runApp(newStore()) {
        searchSurahs("2:34")
        onNodeWithContentDescription(SURAH_SEARCH_HINT).performImeAction()
        assertShown("2. Al-Baqara")
    }

    @Test
    fun theCreditsCarryTheNoticesOfTheIconsTheAppUses() = runApp(newStore()) {
        openSettingsFromAllSurahs()
        onNodeWithText("Thanks").performScrollTo().performClick()
        onNodeWithText("Sources and licences").performScrollTo().performClick()
        onNodeWithText("Software and icons").performScrollTo().performClick()

        onNodeWithText("Icons from Lucide").performScrollTo()
        // The long licence texts sit behind a tap, so they do not push the thanks away.
        onNodeWithText("Read the licenses").performScrollTo().performClick()
        onNodeWithText("Copyright (c) 2026 Lucide Icons and Contributors", substring = true).performScrollTo()
        onNodeWithText("Copyright (c) 2013-present Cole Bemis", substring = true).performScrollTo()
        onNodeWithText(com.example.quran.core.design.icons.LucideLicense.featherIconsUsed.joinToString(", "), substring = true).performScrollTo()
    }

    @Test
    fun theCreditsOfAReciterNameTheMakerAndTheLicenceOfItsPictureAndThankThemPlainly() = runApp(newStore(), startRoutes = parseStartRoute("credits:reciter:ar.saoodshuraym"), ready = "Credits") {
        // The page of the reciter lists the photograph with its maker and its licence, the credit of that one photograph opens from it.
        onNodeWithText("Photograph by Sobi2203").performScrollTo()
        assertTrue(onAllNodesWithText("CC BY-SA 4.0").isNotEmpty())
        onNodeWithText("Photograph by Sobi2203").performClick()
        // The maker of a picture is a person on a platform: a plain thank you, never the du'a that an Islamic institution gets.
        onNodeWithText("Thank you, Sobi2203.", substring = true).performScrollTo()
        assertMissing("Ar-Rahman accept from Sobi2203", substring = true)
    }

    @Test
    fun holdingAnAyahSavesItAndTheSavedPageListsIt() {
        val store = newStore()
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            // The first ayah in view is the one the reader opened at.
            onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[0].performTouchInput { longClick() }
            assertShown("Ayah 34")
            onNodeWithText("Save this ayah").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { SavedPassage(AyahRef(2, 34)) in runBlocking { personalData.savedPassages() } }

            // Back to the All surahs page, and from it to the main menu, where the saved ayat have their line.
            onNodeWithContentDescription("Back").performClick()
            assertOnAllSurahs()
            backToMainMenu()
            onNodeWithText("Saved ayat").performScrollTo().performClick()
            assertShown("Ayah 34 of 286")
        }
    }

    @Test
    fun holdingASavedRowAndChoosingRemoveTakesThatAyahOutOfTheSavedAyahs() {
        val store = newStore()
        runBlocking { personalData.replaceSavedPassages(setOf(SavedPassage(AyahRef(2, 34)), SavedPassage(AyahRef(18, 10)))) }
        runApp(store, ready = "Saved ayat", startRoutes = parseStartRoute("saved")) {
            assertShown("Ayah 34 of 286")

            // The row carries no button: a hold opens a small sheet with Remove, which takes the place out at once (a place is saved again with one hold).
            onNodeWithText("Ayah 34 of 286", useUnmergedTree = true).performTouchInput { longClick() }
            assertShown("Al-Baqara · ayah 34")
            onNodeWithText("Remove").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { SavedPassage(AyahRef(2, 34)) !in runBlocking { personalData.savedPassages() } }
            assertMissing("Ayah 34 of 286")
            // The other one stays.
            assertShown("Ayah 10 of 110")
            assertEquals(setOf(SavedPassage(AyahRef(18, 10))), runBlocking { personalData.savedPassages() })
        }
    }

    @Test
    fun aTypedWordFindsAyahsInTheInstalledTranslations() {
        runApp(newStore()) {
            searchSurahs("iblees")
            // A word of the translations, not a place: each hit stands under its surah with its number, 2:34 under Al-Baqara among them.
            assertShown("Al-Baqara")
            assertShown("2:34", substring = true)
            assertMissing("Nothing for “iblees”")
        }
    }

    @Test
    fun aRelaunchOpensWhereTheReaderStopped() {
        val store = newStore()
        runBlocking { store.savePosition(AyahRef(18, 10)) }
        // The launch itself: no start route is given, the app opens as it does for a reader.
        runApp(store, ready = "18. Al-Kahf", startRoutes = null) { assertShown("18. Al-Kahf") }
    }
}
