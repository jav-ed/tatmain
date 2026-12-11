package com.example.quran.feature.personal.backup

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.quran.FlowTest
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.HighlightColor
import com.example.quran.core.personal.createJvmPersonalData
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The backup page (feature P10), through the whole app: the text that is shared holds what the reader owns, and a pasted backup is merged in or
 * refused with a sentence. The words are the reader's own, never Quran text.
 */
@OptIn(ExperimentalTestApi::class)
class BackupFlowTest : FlowTest() {
    private val ayah34 = SavedPassage(AyahRef(2, 34))

    @Test
    fun theMenuLeadsToTheBackupPageWhichSaysWhatAToBackupWouldHold() {
        runBlocking {
            personalData.replaceSavedPassages(setOf(ayah34))
            personalData.addNote(ayah34, "Remember to be humble")
        }
        runApp(newStore()) {
            openSettingsFromAllSurahs()
            onNodeWithText("Back up and restore").performScrollTo().performClick()
            assertShown("You have 1 saved place and 1 note.")
        }
    }

    @Test
    fun theSharedBackupHoldsWhatTheReaderOwns() {
        runBlocking {
            personalData.replaceSavedPassages(setOf(ayah34))
            personalData.setHighlight(AyahRef(2, 255), HighlightColor.Rose)
            personalData.addNote(ayah34, "Remember to be humble")
        }
        var shared: String? = null
        runApp(newStore(), ready = "Back up", startRoutes = parseStartRoute("backup"), shareText = { shared = it }) {
            onNodeWithText("Share my backup").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { shared != null }
            val text = shared.orEmpty()
            assertTrue("Remember to be humble" in text, "the note is in the backup")
            assertTrue("Rose" in text, "the colour is in the backup")
        }
    }

    @Test
    fun withNoShareSheetThePageOffersOnlyTheCopy() = runApp(newStore(), ready = "Back up", startRoutes = parseStartRoute("backup")) {
        assertShown("Copy my backup")
        assertEquals(0, onAllNodesWithText("Share my backup").size)
    }

    @Test
    fun aPastedBackupIsMergedInAndTheFieldIsEmptiedAfterwards() {
        val otherPhone = createJvmPersonalData()
        runBlocking {
            otherPhone.addNote(ayah34, "From my other phone")
            otherPhone.setHighlight(AyahRef(18, 10), HighlightColor.Blue)
        }
        val text = runBlocking { otherPhone.snapshot().toText() }
        runApp(newStore(), ready = "Back up", startRoutes = parseStartRoute("backup")) {
            onNodeWithText("Restore").assertIsNotEnabled()

            onNodeWithContentDescription("Paste your backup here").performTextInput(text)
            onNodeWithText("Restore").performClick()

            assertShown("Taken in: 2 changes.")
            runBlocking {
                assertEquals("From my other phone", personalData.notes().first().single().body)
                assertEquals(mapOf(AyahRef(18, 10) to HighlightColor.Blue), personalData.highlights().first())
            }
            // The same backup again finds nothing new.
            onNodeWithContentDescription("Paste your backup here").performTextInput(text)
            onNodeWithText("Restore").performClick()
            assertShown("Everything in this backup was here already.")
        }
    }

    @Test
    fun textThatIsNotABackupIsRefusedWithASentenceAndChangesNothing() = runApp(newStore(), ready = "Back up", startRoutes = parseStartRoute("backup")) {
        onNodeWithContentDescription("Paste your backup here").performTextInput("some other text")
        onNodeWithText("Restore").performClick()

        assertShown("This is not a backup of this app")
        assertEquals(0, runBlocking { personalData.notes().first().size })
    }
}
