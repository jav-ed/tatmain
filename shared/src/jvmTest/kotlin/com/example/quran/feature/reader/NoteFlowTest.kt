package com.example.quran.feature.reader

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The reader's notes (feature P4): written from the actions of an ayah, kept in the reader's database, marked under the ayah, changed, taken away
 * after a question, and listed with a search on the Notes page. The words in these tests are the reader's own, never Quran text.
 */
@OptIn(ExperimentalTestApi::class)
class NoteFlowTest : FlowTest() {
    private fun notes() = runBlocking { personalData.notes().first() }

    private val ayah34 = SavedPassage(AyahRef(2, 34))

    // The first ayah in view is the one the reader opened at.
    private fun SkikoComposeUiTest.holdFirstAyah() {
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[0].performTouchInput { longClick() }
        assertShown("Ayah 34")
    }

    @Test
    fun aNoteWrittenFromTheActionsIsKeptAndMarkedUnderTheAyah() = runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
        holdFirstAyah()
        onNodeWithText("Write a note").performClick()
        assertShown("Notes on ayah 34")
        onNodeWithText("Save note").assertIsNotEnabled()

        onNodeWithContentDescription("Write your note").performTextInput("Remember to be humble")
        onNodeWithText("Save note").performClick()

        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { notes().size == 1 }
        assertEquals(ayah34, notes().single().passage)
        assertEquals("Remember to be humble", notes().single().body)
        // The sheet stays open and lists the note, and the field is empty again.
        assertShown("Remember to be humble")
        onNodeWithText("Save note").assertIsNotEnabled()

        onNodeWithContentDescription("Close").performClick()
        // The mark under the ayah shows the first line of the note.
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Notes on ayah 34").isEmpty() }
        assertShown("Remember to be humble")
    }

    @Test
    fun theMarkUnderAnAyahOpensItsNotesAndTheWordsCanBeChanged() {
        runBlocking { personalData.addNote(ayah34, "First thought") }
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            assertShown("First thought")
            onNodeWithText("First thought").performClick()
            assertShown("Notes on ayah 34")

            onNodeWithText("Change").performClick()
            // The field holds the words to change, and the button says what it does now.
            assertShown("Save changes")
            onNodeWithContentDescription("Change your note").performTextInput(" and more")
            onNodeWithText("Save changes").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { notes().singleOrNull()?.body == "First thought and more" }
            assertShown("Save note")
        }
    }

    // Words typed for a new note used to be replaced by the old words of the note that was changed; the new field now waits and keeps them.
    @Test
    fun wordsTypedForANewNoteAreStillThereAfterAnotherNoteWasChangedAndGivenUp() {
        runBlocking { personalData.addNote(ayah34, "First thought") }
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            onNodeWithText("First thought").performClick()
            assertShown("Notes on ayah 34")
            onNodeWithContentDescription("Write your note").performTextInput("Draft words")

            onNodeWithText("Change").performClick()
            // The note's own field takes the place of the note, and the field of the new note waits out of sight.
            assertShown("Save changes")
            assertNotDescribed("Write your note")
            onNodeWithText("Cancel").performClick()

            assertShown("Draft words")
            assertEquals("First thought", notes().single().body)
        }
    }

    @Test
    fun aNoteIsOnlyTakenAwayAfterTheQuestionIsAnsweredYes() {
        runBlocking { personalData.addNote(ayah34, "To be deleted") }
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            holdFirstAyah()
            onNodeWithText("Notes on this ayah (1)").performClick()

            onNodeWithContentDescription("Delete this note").performClick()
            assertShown("Delete this note?")
            // Keep answers no: the note stays and the bin is back.
            onNodeWithText("Keep").performClick()
            assertDescribed("Delete this note")
            assertEquals(1, notes().size)

            onNodeWithContentDescription("Delete this note").performClick()
            onNodeWithText("Delete").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { notes().isEmpty() }
        }
    }

    @Test
    fun anAyahWithSeveralNotesShowsHowManyUnderIt() {
        runBlocking {
            personalData.addNote(ayah34, "One")
            personalData.addNote(ayah34, "Two")
        }
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            assertShown("2 notes")
        }
    }

    @Test
    fun theNotesPageListsTheNotesSearchesThemAndOpensTheReaderAtOne() {
        runBlocking {
            personalData.addNote(ayah34, "Remember to be humble")
            personalData.addNote(SavedPassage(AyahRef(18, 10)), "A prayer for patience")
        }
        runApp(newStore(), ready = "Notes", startRoutes = parseStartRoute("notes")) {
            assertShown("Al-Baqara · ayah 34")
            assertShown("Al-Kahf · ayah 10")

            onNodeWithContentDescription("Search your notes").performTextInput("patience")

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Al-Baqara · ayah 34").isEmpty() }
            assertShown("Al-Kahf · ayah 10")

            onNodeWithText("A prayer for patience").performClick()
            assertShown("18. Al-Kahf")
        }
    }

    @Test
    fun theNotesPageSaysSoWhenThereAreNoneAndTheMainMenuLeadsToIt() = runApp(newStore()) {
        backToMainMenu()
        onNodeWithText("Notes").performScrollTo().performClick()
        assertShown("No notes yet")
        assertShown("Hold an ayah while you read and choose Write a note.")
    }

    @Test
    fun holdingANoteAndAnsweringTheQuestionTakesItAwayFromTheNotesPage() {
        runBlocking { personalData.addNote(ayah34, "Remember to be humble") }
        runApp(newStore(), ready = "Notes", startRoutes = parseStartRoute("notes")) {
            // The row carries no bin: a hold asks at once, and nothing goes before the answer.
            assertEquals(0, onAllNodesWithText("Delete").size)
            onNodeWithText("Remember to be humble", useUnmergedTree = true).performTouchInput { longClick() }
            assertShown("Delete this note?")
            assertEquals(1, notes().size)
            onNodeWithText("Delete").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { notes().isEmpty() }
            assertShown("No notes yet")
            assertShown("Hold an ayah while you read and choose Write a note.")
        }
    }

    @Test
    fun aSlideUncoversDeleteAndTheQuestionStillFollows() {
        runBlocking { personalData.addNote(ayah34, "Remember to be humble") }
        runApp(newStore(), ready = "Notes", startRoutes = parseStartRoute("notes")) {
            onNodeWithText("Remember to be humble", useUnmergedTree = true).performTouchInput { swipeLeft() }
            onNodeWithText("Delete").performClick()
            assertShown("Delete this note?")
            assertEquals(1, notes().size)
            // Keep leaves the note where it was.
            onNodeWithText("Keep").performClick()
            assertEquals(1, notes().size)
            assertShown("Remember to be humble")
        }
    }
}
