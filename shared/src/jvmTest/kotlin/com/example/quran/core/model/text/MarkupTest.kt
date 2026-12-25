package com.example.quran.core.model.text

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SURAH_COUNT
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.model.translation.TranslationInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The reading of the markup inside a translation line (feature S9), on invented letters: only the structure matters here. */
class MarkupTest {
    @Test
    fun aLineWithoutMarkupIsItsOwnPlainTextWithNoMarks() {
        val parsed = Markup.parse("abc def")
        assertEquals("abc def", parsed.plain)
        assertTrue(parsed.marks.isEmpty())
    }

    @Test
    fun anUnderlineCoversTheLettersBetweenItsTags() {
        val parsed = Markup.parse("ab<u>c</U>d")
        assertEquals("abcd", parsed.plain)
        assertEquals(listOf(MarkedSpan(TextMark.Underline, 2, 3)), parsed.marks)
    }

    @Test
    fun tagsMayBeWrittenInEitherCaseAndBoldHasTwoNames() {
        assertEquals(listOf(MarkedSpan(TextMark.Bold, 0, 1)), Markup.parse("<B>x</b>").marks)
        assertEquals(listOf(MarkedSpan(TextMark.Bold, 1, 3)), Markup.parse("a<strong>xy</strong>").marks)
        assertEquals(listOf(MarkedSpan(TextMark.Italic, 0, 2)), Markup.parse("<i>xy</i>").marks)
    }

    @Test
    fun marksMayNestAndAreListedByWhereTheyStart() {
        val parsed = Markup.parse("a<u>b<b>c</b>d</u>e")
        assertEquals("abcde", parsed.plain)
        assertEquals(listOf(MarkedSpan(TextMark.Underline, 1, 4), MarkedSpan(TextMark.Bold, 2, 3)), parsed.marks)
    }

    @Test
    fun anEmptyPairOfTagsMarksNothing() {
        val parsed = Markup.parse("a<u></u>b")
        assertEquals("ab", parsed.plain)
        assertTrue(parsed.marks.isEmpty())
    }

    @Test
    fun aTagThisAppDoesNotDrawStopsTheReading() {
        assertFailsWith<IllegalArgumentException> { Markup.parse("a<x>b</x>") }
        assertFailsWith<IllegalArgumentException> { Markup.parse("a<br>b") }
    }

    @Test
    fun aClosingBracketThatClosesNoTagIsALetterOfTheText() {
        val parsed = Markup.parse("> a > b")
        assertEquals("> a > b", parsed.plain)
        assertTrue(parsed.marks.isEmpty())
        assertTrue(!Markup.hasMarkup("> a"))
    }

    @Test
    fun brokenMarkupStopsTheReading() {
        assertFailsWith<IllegalArgumentException> { Markup.parse("a < b") }
        assertFailsWith<IllegalArgumentException> { Markup.parse("<u>a") }
        assertFailsWith<IllegalArgumentException> { Markup.parse("a</u>") }
        assertFailsWith<IllegalArgumentException> { Markup.parse("<u>a</b>") }
        assertFailsWith<IllegalArgumentException> { Markup.parse("<u>a</U") }
    }

    @Test
    fun aTranslationWithoutMarkupKeepsItsVeryTextAsThePlainText() {
        val passages = Passages(List(SURAH_COUNT) { listOf("one", "two") })
        val translation = Translation(TranslationInfo("x.y", "Name", "Translator", "Language", "Update", "Source"), passages)
        assertSame(passages, translation.plain)
    }

    @Test
    fun aTranslationWithMarkupHasTheLettersWithoutTagsAsItsPlainText() {
        val passages = Passages(List(SURAH_COUNT) { listOf("a<u>b</U>c", "plain") })
        val translation = Translation(TranslationInfo("x.y", "Name", "Translator", "Language", "Update", "Source"), passages)
        assertEquals("abc", translation.plain.ayah(AyahRef(1, 1)))
        assertEquals("plain", translation.plain.ayah(AyahRef(1, 2)))
        // What was imported is still there with its tags.
        assertEquals("a<u>b</U>c", translation.passages.ayah(AyahRef(1, 1)))
    }
}
