package com.example.quran.feature.dua

import com.example.quran.core.dua.Dua
import com.example.quran.core.dua.DuaSource
import com.example.quran.core.dua.Origin
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.model.testMetadata
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The lines under the name of a dua and under the count of a topic. The duas are made up, their places are only numbers and the names of the surahs are the test metadata's. */
class DuaWordsTest {
    private val metadata = testMetadata(ayahCount = 20)

    private fun fromQuran(vararg passages: SavedPassage) = Dua.FromQuran("made-up", "essentials", "Made up", passages.toList(), Origin.Provider)

    private val oneAyah = fromQuran(SavedPassage(AyahRef(2, 5)))
    private val oneRun = fromQuran(SavedPassage(AyahRef(2, 5), AyahRef(2, 7)))
    private val twoPassages = fromQuran(SavedPassage(AyahRef(2, 5)), SavedPassage(AyahRef(3, 1), AyahRef(3, 4)))
    private val hadith = Dua.FromSunnah("made-up-hadith", "essentials", "Made up", "w", null, null, DuaSource("Made up book", "12"), null, Origin.Ours)

    // The line says what the dua is: its place for one passage, how much it holds for several, and the collection and number for a hadith.
    @Test
    fun theLineUnderADuaSaysItsPlaceOrHowMuchItHolds() {
        assertEquals("Surah 2 · ayah 5", DuaWords.sizeLine(oneAyah, metadata))
        assertEquals("Surah 2 · ayat 5 to 7", DuaWords.sizeLine(oneRun, metadata))
        assertEquals("2 passages · 5 ayat", DuaWords.sizeLine(twoPassages, metadata))
        assertEquals("Made up book · 12", DuaWords.sizeLine(hadith, metadata))
    }

    // A topic adds up what its duas hold, with one passage and one ayah in the singular; duas of the Sunnah alone have no passage to add, so there is no line.
    @Test
    fun aTopicAddsUpWhatItsDuasHoldAndAHadithAddsNothing() {
        assertEquals("3 passages · 6 ayat", DuaWords.topicSize(listOf(oneAyah, twoPassages)))
        assertEquals("1 passage · 1 ayah", DuaWords.topicSize(listOf(oneAyah, hadith)))
        assertNull(DuaWords.topicSize(listOf(hadith)))
    }
}
