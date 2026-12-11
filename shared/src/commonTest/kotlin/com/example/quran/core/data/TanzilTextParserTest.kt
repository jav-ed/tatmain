package com.example.quran.core.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Checks how the parser treats malformed input. The sample lines use plain placeholder words, never
 * Quran text: only the shape of the lines matters here.
 */
class TanzilTextParserTest {
    @Test
    fun keepsTextExactlyIncludingSpacesAndBars() {
        val file = TanzilTextParser.parse("1|1| two  spaces | and a bar \n1|2|x\n\n# note\n")
        assertEquals(listOf(" two  spaces | and a bar ", "x"), file.passages.surah(1))
        assertEquals(listOf("", "# note", ""), file.footer)
    }

    @Test
    fun rejectsCarriageReturns() {
        assertFailsWith<IllegalArgumentException> { TanzilTextParser.parse("1|1|x\r\n") }
    }

    @Test
    fun rejectsAnAyahOutOfOrder() {
        assertFailsWith<IllegalArgumentException> { TanzilTextParser.parse("1|1|x\n1|3|x\n") }
        assertFailsWith<IllegalArgumentException> { TanzilTextParser.parse("1|1|x\n3|1|x\n") }
    }

    @Test
    fun rejectsALineThatIsNotInTheForm() {
        assertFailsWith<IllegalArgumentException> { TanzilTextParser.parse("1|1|x\njust some words\n") }
        assertFailsWith<IllegalArgumentException> { TanzilTextParser.parse("a|b|x\n") }
    }

    @Test
    fun rejectsEmptyTextAndTextAfterTheFooter() {
        assertFailsWith<IllegalArgumentException> { TanzilTextParser.parse("1|1|\n") }
        assertFailsWith<IllegalArgumentException> { TanzilTextParser.parse("1|1|x\n# note\n1|2|x\n") }
    }

    @Test
    fun rejectsASurahOutsideTheQuran() {
        assertFailsWith<IllegalArgumentException> { TanzilTextParser.parse("115|1|x\n") }
    }
}
