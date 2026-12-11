package com.example.quran.core.audio.timing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AyahTimesParserTest {
    // The shape the Timing API of MP3Quran.net sends: more fields than the player needs, as they come.
    private fun row(ayah: Int, start: Long, end: Long) =
        """{"ayah":$ayah,"polygon":"181.08,18.31 57.54,18.31","start_time":$start,"end_time":$end,"x":"66.48","y":"34.46","page":"https:\/\/www.mp3quran.net\/api\/quran_pages_svg\/001.svg"}"""

    private fun table(vararg rows: String) = rows.joinToString(",", "[", "]")

    private val valid = "[" + listOf(row(1, 4300, 7300), row(2, 7300, 12560), row(3, 12560, 14840)).joinToString(",") + "]"

    @Test
    fun readsTheSourceStartAndEndOfEveryAyah() {
        val times = AyahTimesParser.parse(valid, ayahCount = 3)
        assertEquals(listOf(4300L, 7300L, 12560L), times.startsMillis)
        assertEquals(listOf(7300L, 12560L, 14840L), times.endsMillis)
    }

    @Test
    fun aListWithAnotherNumberOfAyahsIsRefused() {
        assertFailsWith<BadTimesFile> { AyahTimesParser.parse(valid, ayahCount = 4) }
        assertFailsWith<BadTimesFile> { AyahTimesParser.parse(valid, ayahCount = 2) }
    }

    // Ten voices of MP3Quran publish this shape: a row 0 from 0 ms to where ayah 1 starts, then the ayat as everywhere else.
    @Test
    fun aLeadInRowIsSetAsideAndItsSoundBelongsToAyahOne() {
        val times = AyahTimesParser.parse(table(row(0, 0, 4300), row(1, 4300, 7300), row(2, 7300, 12560)), ayahCount = 2)
        assertEquals(listOf(4300L, 7300L), times.startsMillis)
        assertEquals(listOf(7300L, 12560L), times.endsMillis)
        assertEquals(0L, times.startOf(1))
        assertEquals(1, times.ayahAt(2000))
        assertEquals(2, times.ayahAt(7300))
    }

    @Test
    fun everyOtherExtraRowIsRefusedWhole() {
        val ayat = arrayOf(row(1, 4300, 7300), row(2, 7300, 12560))
        val refused = listOf(
            "it stops before ayah 1" to table(row(0, 0, 4000), *ayat),
            "it starts late" to table(row(0, 100, 4300), *ayat),
            "it has no length" to table(row(0, 0, 0), row(1, 0, 7300), row(2, 7300, 12560)),
            "it is not first" to table(ayat[0], row(0, 0, 4300), ayat[1]),
            "it comes twice" to table(row(0, 0, 2000), row(0, 2000, 4300), *ayat),
            "an extra row that is not numbered 0" to table(row(1, 0, 4300), *ayat),
            "a row after the last ayah" to table(*ayat, row(3, 12560, 14840)),
            "a gap behind the lead-in" to table(row(0, 0, 4300), ayat[0], row(3, 7300, 12560)),
        )
        refused.forEach { (what, text) -> assertFailsWith<BadTimesFile>(what) { AyahTimesParser.parse(text, ayahCount = 2) } }
        // A lead-in never stands in for an ayah that is missing.
        assertFailsWith<BadTimesFile> { AyahTimesParser.parse(table(row(0, 0, 4300), ayat[0]), ayahCount = 2) }
    }

    @Test
    fun ayahsOutOfOrderAreRefused() {
        val swapped = "[" + listOf(row(2, 4300, 7300), row(1, 7300, 12560)).joinToString(",") + "]"
        assertFailsWith<BadTimesFile> { AyahTimesParser.parse(swapped, ayahCount = 2) }
    }

    @Test
    fun timesThatGoBackOrHaveNoLengthAreRefused() {
        val overlapping = "[" + listOf(row(1, 4300, 7300), row(2, 7000, 12560)).joinToString(",") + "]"
        val empty = "[" + listOf(row(1, 4300, 4300)).joinToString(",") + "]"
        assertFailsWith<BadTimesFile> { AyahTimesParser.parse(overlapping, ayahCount = 2) }
        assertFailsWith<BadTimesFile> { AyahTimesParser.parse(empty, ayahCount = 1) }
    }

    @Test
    fun aMissingFieldAndTextThatIsNoListAreRefused() {
        assertFailsWith<BadTimesFile> { AyahTimesParser.parse("""[{"ayah":1,"start_time":0}]""", ayahCount = 1) }
        assertFailsWith<BadTimesFile> { AyahTimesParser.parse("""{"ayah":1}""", ayahCount = 1) }
        assertFailsWith<BadTimesFile> { AyahTimesParser.parse("not json", ayahCount = 1) }
        assertFailsWith<BadTimesFile> { AyahTimesParser.parse("""[{"ayah":"one","start_time":0,"end_time":5}]""", ayahCount = 1) }
    }
}
