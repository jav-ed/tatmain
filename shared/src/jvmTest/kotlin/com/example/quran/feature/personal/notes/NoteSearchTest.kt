package com.example.quran.feature.personal.notes

import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.Note
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The search of the Notes page and the words that say where a note lies, on the real imported surah metadata: names, numbers and the reader's own words only. */
class NoteSearchTest {
    private val metadata = TanzilMetadataParser.parse(
        File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true),
    )

    private fun note(id: String, passage: SavedPassage, body: String) = Note(id, passage, body, createdAt = 0, updatedAt = 0)

    private val notes = listOf(
        note("a", SavedPassage(AyahRef(2, 34)), "Remember to be humble"),
        note("b", SavedPassage(AyahRef(2, 5), AyahRef(2, 9)), "Ask about the first verses\nwith my teacher"),
        note("c", SavedPassage(AyahRef(18, 10)), "A prayer for patience"),
    )

    private fun found(query: String) = notes.matching(query, metadata).map { it.id }

    @Test
    fun nothingTypedGivesEveryNote() {
        assertEquals(listOf("a", "b", "c"), found(""))
        assertEquals(listOf("a", "b", "c"), found("   "))
    }

    @Test
    fun aWordOfTheNoteFindsItInAnyCase() {
        assertEquals(listOf("c"), found("PATIENCE"))
        assertEquals(listOf("b"), found("teacher"))
    }

    @Test
    fun everyWordTypedMustBeFoundInAnyOrder() {
        assertEquals(listOf("b"), found("teacher first"))
        assertEquals(emptyList(), found("teacher patience"))
    }

    @Test
    fun theNameOfTheSurahFindsItsNotes() {
        assertEquals(listOf("a", "b"), found("baqara"))
        assertEquals(listOf("c"), found("kahf"))
    }

    @Test
    fun thePlaceFindsTheNoteOnIt() {
        assertEquals(listOf("a"), found("2:34"))
        assertEquals(listOf("b"), found("2:5-9"))
    }

    @Test
    fun aWordNoNoteHasFindsNothing() {
        assertEquals(emptyList(), found("zzzz"))
    }

    @Test
    fun aPlaceIsSaidInWordsWithTheSurahName() {
        assertEquals("Al-Baqara · ayah 34", placeOf(SavedPassage(AyahRef(2, 34)), metadata))
        assertEquals("Al-Baqara · ayat 5 to 9", placeOf(SavedPassage(AyahRef(2, 5), AyahRef(2, 9)), metadata))
    }
}
