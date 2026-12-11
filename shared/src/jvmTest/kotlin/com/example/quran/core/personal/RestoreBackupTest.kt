package com.example.quran.core.personal

import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Restoring a backup text on the real surah metadata (feature P10): what is taken in, what is refused with a sentence, and that a refused text
 * changes nothing. Only places, colours, names and the reader's own words are used, never Quran text.
 */
class RestoreBackupTest {
    private val metadata = TanzilMetadataParser.parse(
        File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true),
    )

    private fun passage(surah: Int, first: Int, last: Int = first) = SavedPassage(AyahRef(surah, first), AyahRef(surah, last))

    // A phone that holds one of everything, and the text of its backup.
    private fun oldPhone(): Pair<PersonalData, String> {
        val phone = createJvmPersonalData()
        runBlocking {
            phone.replaceSavedPassages(setOf(passage(2, 34), passage(18, 10, 12)))
            phone.setHighlight(AyahRef(2, 255), HighlightColor.Green)
            phone.addNote(passage(2, 34), "Remember to be humble")
            val made = phone.addCollection("Patience")
            phone.addToCollection(made.id, passage(18, 10))
        }
        return phone to runBlocking { phone.snapshot().toText() }
    }

    private fun restore(into: PersonalData, text: String) = runBlocking { into.restoreFrom(text, metadata) }

    @Test
    fun aBackupOfOnePhoneArrivesOnAnEmptyOne() {
        val (_, text) = oldPhone()
        val fresh = createJvmPersonalData()

        val result = restore(fresh, text)

        assertEquals(RestoreResult.TakenIn(changed = 6), result)
        runBlocking {
            assertEquals(setOf(passage(2, 34), passage(18, 10, 12)), fresh.savedPassages())
            assertEquals(mapOf(AyahRef(2, 255) to HighlightColor.Green), fresh.highlights().first())
            assertEquals("Remember to be humble", fresh.notes().first().single().body)
            val collection = fresh.collections().first().single()
            assertEquals("Patience", collection.name)
            assertEquals(listOf(passage(18, 10)), collection.passages)
        }
    }

    @Test
    fun theSameBackupRestoredAgainChangesNothing() {
        val (_, text) = oldPhone()
        val fresh = createJvmPersonalData()
        restore(fresh, text)

        assertEquals(RestoreResult.TakenIn(changed = 0), restore(fresh, text))
    }

    @Test
    fun whatThePhoneHasStaysWhenTheBackupDoesNotMentionIt() {
        val (_, text) = oldPhone()
        val other = createJvmPersonalData()
        runBlocking { other.addNote(passage(1, 1), "My own note") }

        restore(other, text)

        runBlocking { assertEquals(setOf("My own note", "Remember to be humble"), other.notes().first().map { it.body }.toSet()) }
    }

    @Test
    fun textThatIsNotABackupIsRefusedWithASentence() {
        val fresh = createJvmPersonalData()
        assertEquals(RestoreResult.Refused("This is not a backup of this app"), restore(fresh, "hello"))
        assertEquals(RestoreResult.Refused("This is not a backup of this app"), restore(fresh, ""))
        assertEquals(RestoreResult.Refused("This is not a backup of this app"), restore(fresh, "{\"surprise\": 1}"))
    }

    @Test
    fun aBackupOfANewerVersionIsRefusedAndSaysSo() {
        val result = restore(createJvmPersonalData(), PersonalSnapshot(format = SNAPSHOT_FORMAT + 1).toText())
        assertTrue(assertIs<RestoreResult.Refused>(result).reason.contains("newer version"), "$result")
    }

    @Test
    fun aPlaceTheQuranDoesNotHaveRefusesTheWholeBackupAndChangesNothing() {
        val fresh = createJvmPersonalData()
        // Al-Baqara has 286 ayat. The first row is good, the second is not.
        val text = PersonalSnapshot(savedPassages = listOf(SavedPassageRow(2, 34, 34, 5, false), SavedPassageRow(2, 287, 287, 5, false))).toText()

        val result = restore(fresh, text)

        assertTrue(assertIs<RestoreResult.Refused>(result).reason.contains("(2:287)"), "$result")
        assertEquals(emptySet(), runBlocking { fresh.savedPassages() })
    }

    @Test
    fun aSurahNumberOutsideTheQuranIsRefused() {
        val text = PersonalSnapshot(highlights = listOf(HighlightRow(115, 1, "Gold", 5, false))).toText()
        assertIs<RestoreResult.Refused>(restore(createJvmPersonalData(), text))
    }

    @Test
    fun aRowTheAppCannotReadRefusesTheWholeBackupAndChangesNothing() {
        val fresh = createJvmPersonalData()
        val good = SavedPassageRow(2, 34, 34, 5, false)
        for (broken in listOf(
            PersonalSnapshot(savedPassages = listOf(good), highlights = listOf(HighlightRow(2, 35, "Purple", 5, false))),
            PersonalSnapshot(savedPassages = listOf(good), notes = listOf(NoteRow("n", 2, 3, 3, "  ", 5, 5, false))),
            PersonalSnapshot(savedPassages = listOf(good), collections = listOf(CollectionRow("c", "", 5, 5, false))),
            PersonalSnapshot(savedPassages = listOf(good), collectionItems = listOf(CollectionItemRow("c", 2, 9, 3, 5, false))),
        )) {
            assertIs<RestoreResult.Refused>(restore(fresh, broken.toText()), "$broken")
        }
        assertEquals(emptySet(), runBlocking { fresh.savedPassages() })
    }

    @Test
    fun spacesAroundThePastedTextDoNotMatter() {
        val (_, text) = oldPhone()
        assertEquals(RestoreResult.TakenIn(changed = 6), restore(createJvmPersonalData(), "\n  $text \n\n"))
    }
}
