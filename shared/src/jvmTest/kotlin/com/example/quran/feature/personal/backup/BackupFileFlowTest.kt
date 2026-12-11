package com.example.quran.feature.personal.backup

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.HighlightColor
import com.example.quran.core.personal.PersonalSnapshot
import com.example.quran.core.personal.createJvmPersonalData
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The backup as a file (feature P10) through the whole app, with a file chooser that the test plays: what is handed over to be saved, what the
 * page says after saving, cancelling and failing, and the merge of a file that is opened. The words are the reader's own, never Quran text.
 */
@OptIn(ExperimentalTestApi::class)
class BackupFileFlowTest : FlowTest() {
    private val ayah34 = SavedPassage(AyahRef(2, 34))

    // A file chooser that answers as the test says and remembers what it was asked to save.
    private class FakeFiles(var saveResult: SaveResult = SaveResult.Saved, var openResult: OpenResult = OpenResult.Cancelled) {
        val saved = mutableListOf<Pair<String, String>>()
        val files = BackupFiles(
            save = { name, text ->
                saved += name to text
                saveResult
            },
            open = { openResult },
        )
    }

    private fun notes() = runBlocking { personalData.notes().first() }

    @Test
    fun theBackupIsSavedUnderTheDaysNameWithWhatTheReaderOwns() {
        runBlocking {
            personalData.setHighlight(AyahRef(2, 255), HighlightColor.Rose)
            personalData.addNote(ayah34, "Remember to be humble")
        }
        val chooser = FakeFiles()
        runApp(newStore(), ready = "Back up", startRoutes = parseStartRoute("backup"), backupFiles = chooser.files) {
            onNodeWithText("Save as a file").performClick()

            assertShown("Saved. Keep the file where you keep important things.")
            val (name, text) = chooser.saved.single()
            assertTrue(Regex("quran-app-backup-\\d{4}-\\d{2}-\\d{2}\\.json").matches(name), "the file name was $name")
            assertTrue("Remember to be humble" in text, "the note is in the file")
            assertTrue("Rose" in text, "the colour is in the file")
        }
    }

    @Test
    fun aCancelledSaveSaysNothing() {
        val chooser = FakeFiles(saveResult = SaveResult.Cancelled)
        runApp(newStore(), ready = "Back up", startRoutes = parseStartRoute("backup"), backupFiles = chooser.files) {
            onNodeWithText("Save as a file").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { chooser.saved.size == 1 }
            waitForIdle()
            assertMissing("Saved. Keep the file where you keep important things.")
            assertEquals(0, onAllNodesWithText("The file could not be saved").size)
        }
    }

    @Test
    fun aSaveThatFailedSaysWhy() {
        val chooser = FakeFiles(saveResult = SaveResult.Failed("there is no room left on the phone"))
        runApp(newStore(), ready = "Back up", startRoutes = parseStartRoute("backup"), backupFiles = chooser.files) {
            onNodeWithText("Save as a file").performClick()
            assertShown("The file could not be saved: there is no room left on the phone.")
        }
    }

    @Test
    fun anOpenedFileIsMergedInLikeAPastedBackup() {
        val otherPhone = createJvmPersonalData()
        runBlocking {
            otherPhone.addNote(ayah34, "From my other phone")
            otherPhone.setHighlight(AyahRef(18, 10), HighlightColor.Blue)
        }
        val chooser = FakeFiles(openResult = OpenResult.Opened(runBlocking { otherPhone.snapshot().toText() }))
        runApp(newStore(), ready = "Back up", startRoutes = parseStartRoute("backup"), backupFiles = chooser.files) {
            onNodeWithText("Open a backup file").performClick()

            assertShown("Taken in: 2 changes.")
            assertEquals(listOf("From my other phone"), notes().map { it.body })
        }
    }

    @Test
    fun anOpenedFileThatIsNoBackupIsRefusedAndChangesNothing() {
        val chooser = FakeFiles(openResult = OpenResult.Opened("this is only a few words"))
        val reason = runCatching { PersonalSnapshot.fromText("this is only a few words") }.exceptionOrNull()?.message
        runApp(newStore(), ready = "Back up", startRoutes = parseStartRoute("backup"), backupFiles = chooser.files) {
            onNodeWithText("Open a backup file").performClick()

            assertShown(reason ?: error("the text should have been refused"))
            assertEquals(emptyList(), notes())
        }
    }

    @Test
    fun aFileThatCouldNotBeReadSaysWhy() {
        val chooser = FakeFiles(openResult = OpenResult.Failed("This file is too big to be a backup."))
        runApp(newStore(), ready = "Back up", startRoutes = parseStartRoute("backup"), backupFiles = chooser.files) {
            onNodeWithText("Open a backup file").performClick()
            assertShown("This file is too big to be a backup.")
        }
    }

    @Test
    fun withNoFileChooserThePageOffersNoFileButtons() = runApp(newStore(), ready = "Back up", startRoutes = parseStartRoute("backup")) {
        assertEquals(0, onAllNodesWithText("Save as a file").size)
        assertEquals(0, onAllNodesWithText("Open a backup file").size)
    }
}
