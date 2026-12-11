package com.example.quran.core.personal

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.db.PersonalDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The reader's own data on SQLite (features P1, P2, P4, P5 and P10): what is written comes back, what is taken away stays as a mark, and two copies merge by the newer change. */
class SqlPersonalDataTest {
    // One phone: its own database in memory, a clock that the test moves by hand and ids that count up (the prefix tells the phones apart).
    private class Phone(prefix: String = "n") {
        var time = 1_000L
        private var counter = 0
        val data = SqlPersonalData(
            PersonalDatabase(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = PersonalDatabase.Schema)),
            now = { time },
            newId = { "$prefix${++counter}" },
        )

        fun later(): Phone = apply { time += 1_000L }
    }

    private val phone = Phone()
    private val data get() = phone.data
    private fun passage(surah: Int, first: Int, last: Int = first) = SavedPassage(AyahRef(surah, first), AyahRef(surah, last))

    @Test
    fun savedPlacesComeBackAndReplacingSetsExactlyTheNewOnes() = runBlocking {
        assertEquals(emptySet(), data.savedPassages())
        data.replaceSavedPassages(setOf(passage(2, 34), passage(18, 10), passage(2, 5, 9)))
        assertEquals(setOf(passage(2, 34), passage(18, 10), passage(2, 5, 9)), data.savedPassages())

        phone.later()
        data.replaceSavedPassages(setOf(passage(1, 1), passage(18, 10)))
        assertEquals(setOf(passage(1, 1), passage(18, 10)), data.savedPassages())
    }

    @Test
    fun aPlaceTakenAwayStaysAsAMarkAndComesBackWhenSavedAgain() = runBlocking {
        data.replaceSavedPassages(setOf(passage(2, 34)))
        phone.later()
        data.replaceSavedPassages(emptySet())
        assertEquals(emptySet(), data.savedPassages())
        // The row is still there, marked, with the time it was taken away.
        assertEquals(listOf(SavedPassageRow(2, 34, 34, 2_000L, deleted = true)), data.snapshot().savedPassages)

        phone.later()
        data.replaceSavedPassages(setOf(passage(2, 34)))
        assertEquals(setOf(passage(2, 34)), data.savedPassages())
        assertEquals(listOf(SavedPassageRow(2, 34, 34, 3_000L, deleted = false)), data.snapshot().savedPassages)
    }

    @Test
    fun aPlaceThatStaysSavedIsNotTouched() = runBlocking {
        data.replaceSavedPassages(setOf(passage(2, 34)))
        phone.later()
        data.replaceSavedPassages(setOf(passage(2, 34), passage(18, 10)))
        assertEquals(listOf(1_000L, 2_000L), data.snapshot().savedPassages.map { it.updatedAt })
    }

    @Test
    fun highlightsAreSetChangedAndTakenAwayAndTheFlowFollows() = runBlocking {
        assertEquals(emptyMap(), data.highlights().first())
        data.setHighlight(AyahRef(2, 34), HighlightColor.Gold)
        data.setHighlight(AyahRef(18, 10), HighlightColor.Blue)
        assertEquals(mapOf(AyahRef(2, 34) to HighlightColor.Gold, AyahRef(18, 10) to HighlightColor.Blue), data.highlights().first())

        phone.later()
        data.setHighlight(AyahRef(2, 34), HighlightColor.Rose)
        data.setHighlight(AyahRef(18, 10), null)
        assertEquals(mapOf(AyahRef(2, 34) to HighlightColor.Rose), data.highlights().first())
        // Taking away an ayah that has no colour changes nothing.
        data.setHighlight(AyahRef(3, 1), null)
        assertEquals(2, data.snapshot().highlights.size)
    }

    @Test
    fun notesAreWrittenEditedAndTakenAway() = runBlocking {
        val first = data.addNote(passage(2, 34), "Remember this at night")
        phone.later()
        val second = data.addNote(passage(2, 5, 9), "About guidance")
        assertEquals(listOf("n1", "n2"), listOf(first.id, second.id))
        // Reading order: the run that starts at ayah 5 comes before ayah 34.
        assertEquals(listOf(second, first), data.notes().first())

        phone.later()
        data.editNote(first.id, "Remember this at night, and at dawn")
        val edited = data.notes().first().single { it.id == first.id }
        assertEquals("Remember this at night, and at dawn", edited.body)
        assertEquals(first.createdAt, edited.createdAt)
        assertEquals(3_000L, edited.updatedAt)

        data.deleteNote(first.id)
        assertEquals(listOf(second), data.notes().first())
        assertTrue(data.snapshot().notes.single { it.id == first.id }.deleted)
    }

    @Test
    fun aNoteNeedsWordsAndAnUnknownNoteIsAMistake() = runBlocking {
        assertFailsWith<IllegalArgumentException> { data.addNote(passage(2, 34), "   ") }
        val note = data.addNote(passage(2, 34), "words")
        assertFailsWith<IllegalArgumentException> { data.editNote(note.id, "") }
        assertFailsWith<IllegalStateException> { data.editNote("nobody", "words") }
        data.deleteNote(note.id)
        assertFailsWith<IllegalStateException> { data.deleteNote(note.id) }
        Unit
    }

    @Test
    fun collectionsHoldPlacesRenameAndGoWithTheirPlaces() = runBlocking {
        val mother = data.addCollection("  For my mother ")
        phone.later()
        val patience = data.addCollection("Patience")
        assertEquals("For my mother", mother.name)

        data.addToCollection(mother.id, passage(2, 34))
        data.addToCollection(mother.id, passage(2, 5, 9))
        data.addToCollection(patience.id, passage(2, 34))
        // The same place twice is one place.
        data.addToCollection(mother.id, passage(2, 34))
        val all = data.collections().first()
        assertEquals(listOf("For my mother", "Patience"), all.map { it.name })
        assertEquals(listOf(passage(2, 5, 9), passage(2, 34)), all[0].passages)
        assertEquals(listOf(passage(2, 34)), all[1].passages)

        phone.later()
        data.removeFromCollection(mother.id, passage(2, 34))
        data.renameCollection(patience.id, "Sabr")
        data.deleteCollection(mother.id)
        val rest = data.collections().first()
        assertEquals(listOf("Sabr"), rest.map { it.name })
        assertEquals(listOf(passage(2, 34)), rest.single().passages)
    }

    @Test
    fun aCollectionNeedsANameAndAnUnknownOneIsAMistake() = runBlocking {
        assertFailsWith<IllegalArgumentException> { data.addCollection("  ") }
        assertFailsWith<IllegalStateException> { data.addToCollection("nobody", passage(2, 34)) }
        val list = data.addCollection("List")
        data.deleteCollection(list.id)
        assertFailsWith<IllegalStateException> { data.renameCollection(list.id, "Again") }
        Unit
    }

    @Test
    fun aBackupOfOnePhoneRestoresEverythingOnAnEmptyOne() = runBlocking {
        data.replaceSavedPassages(setOf(passage(2, 34), passage(18, 10)))
        data.setHighlight(AyahRef(2, 34), HighlightColor.Green)
        val note = data.addNote(passage(2, 34), "words")
        val list = data.addCollection("List")
        data.addToCollection(list.id, passage(18, 10))

        val text = data.snapshot().toText()
        val other = Phone("m")
        val changed = other.data.merge(PersonalSnapshot.fromText(text))

        assertEquals(6, changed)
        assertEquals(setOf(passage(2, 34), passage(18, 10)), other.data.savedPassages())
        assertEquals(mapOf(AyahRef(2, 34) to HighlightColor.Green), other.data.highlights().first())
        assertEquals(listOf(note), other.data.notes().first())
        assertEquals(listOf(AyahCollection(list.id, "List", listOf(passage(18, 10)), list.createdAt)), other.data.collections().first())
    }

    @Test
    fun mergingKeepsTheNewerChangeOfEachRowWhicheverSideItIsOn() = runBlocking {
        val a = Phone("a")
        val b = Phone("b")
        val note = a.data.addNote(passage(2, 34), "first words")
        b.data.merge(a.data.snapshot())

        // Both change the same note, b later than a.
        a.later().data.editNote(note.id, "a changed it")
        b.later().later().data.editNote(note.id, "b changed it later")
        a.data.setHighlight(AyahRef(2, 1), HighlightColor.Gold)

        a.data.merge(b.data.snapshot())
        b.data.merge(a.data.snapshot())

        assertEquals("b changed it later", a.data.notes().first().single().body)
        assertEquals("b changed it later", b.data.notes().first().single().body)
        assertEquals(mapOf(AyahRef(2, 1) to HighlightColor.Gold), b.data.highlights().first())
    }

    @Test
    fun aRemovalThatIsNewerReachesTheOtherCopyAndASaveThatIsNewerThanARemovalWins() = runBlocking {
        val a = Phone("a")
        val b = Phone("b")
        a.data.replaceSavedPassages(setOf(passage(2, 34), passage(18, 10)))
        b.data.merge(a.data.snapshot())

        // a takes 2:34 away at 2000, b takes 18:10 away at 1500.
        a.later().data.replaceSavedPassages(setOf(passage(18, 10)))
        b.time = 1_500L
        b.data.replaceSavedPassages(setOf(passage(2, 34)))
        b.data.merge(a.data.snapshot())
        a.data.merge(b.data.snapshot())
        assertEquals(emptySet(), a.data.savedPassages())
        assertEquals(emptySet(), b.data.savedPassages())

        // a saves 18:10 again at 3000, which is newer than b's removal at 1500, so it comes back on both.
        a.time = 3_000L
        a.data.replaceSavedPassages(setOf(passage(18, 10)))
        b.data.merge(a.data.snapshot())
        a.data.merge(b.data.snapshot())
        assertEquals(setOf(passage(18, 10)), a.data.savedPassages())
        assertEquals(setOf(passage(18, 10)), b.data.savedPassages())
    }

    @Test
    fun theSameTimeKeepsWhatThePhoneHas() = runBlocking {
        val a = Phone("a")
        val b = Phone("b")
        val note = a.data.addNote(passage(2, 34), "from a")
        b.data.merge(a.data.snapshot())
        a.data.editNote(note.id, "a at the same time")
        b.data.editNote(note.id, "b at the same time")

        a.data.merge(b.data.snapshot())
        assertEquals("a at the same time", a.data.notes().first().single().body)
    }

    @Test
    fun aSnapshotWithOneBrokenRowChangesNothing() = runBlocking {
        val good = PersonalSnapshot(savedPassages = listOf(SavedPassageRow(2, 34, 34, 5_000L, deleted = false)))
        val broken = good.copy(highlights = listOf(HighlightRow(2, 34, "Orange", 5_000L, deleted = false)))
        assertFailsWith<IllegalArgumentException> { data.merge(broken) }
        assertEquals(emptySet(), data.savedPassages())

        val backwards = good.copy(notes = listOf(NoteRow("x", 2, 9, 5, "words", 1L, 1L, deleted = false)))
        assertFailsWith<IllegalArgumentException> { data.merge(backwards) }
        assertEquals(emptySet(), data.savedPassages())
    }

    @Test
    fun theBackupTextRoundTripsAndRefusesWhatIsNotAnApp() = runBlocking {
        data.replaceSavedPassages(setOf(passage(2, 34)))
        data.addNote(passage(2, 34), "words with \"quotes\" and a new\nline")
        val snapshot = data.snapshot()
        assertEquals(snapshot, PersonalSnapshot.fromText(snapshot.toText()))

        assertFailsWith<IllegalArgumentException> { PersonalSnapshot.fromText("hello") }
        assertFailsWith<IllegalArgumentException> { PersonalSnapshot.fromText("""{"format":1,"somethingElse":true}""") }
        val newer = assertFailsWith<IllegalArgumentException> { PersonalSnapshot.fromText("""{"format":${SNAPSHOT_FORMAT + 1}}""") }
        assertTrue(newer.message!!.contains("newer version"), newer.message)
    }

    @Test
    fun theSnapshotNamesEveryPlaceSoTheCallerCanCheckThemAgainstTheQuran() = runBlocking {
        data.replaceSavedPassages(setOf(passage(2, 5, 9)))
        data.setHighlight(AyahRef(18, 10), HighlightColor.Blue)
        assertEquals(setOf(AyahRef(2, 5), AyahRef(2, 9), AyahRef(18, 10)), data.snapshot().places().toSet())
    }
}
