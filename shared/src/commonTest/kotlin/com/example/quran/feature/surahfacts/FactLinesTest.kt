package com.example.quran.feature.surahfacts

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.RevelationPlace
import com.example.quran.core.model.Sajdah
import com.example.quran.core.model.SurahInfo
import kotlin.test.Test
import kotlin.test.assertEquals

class FactLinesTest {
    private val surah = SurahInfo(
        number = 7, ayahCount = 206, arabicName = "arabic", transliteratedName = "Name", englishName = "English",
        revelationPlace = RevelationPlace.Meccan, revelationOrder = 39, rukuCount = 24,
    )

    private fun facts(prostrations: List<Sajdah> = emptyList(), firstJuz: Int = 8, lastJuz: Int = 9) =
        SurahFacts(surah, wordCount = 3_345, firstJuz = firstJuz, lastJuz = lastJuz, firstPage = 151, lastPage = 176, prostrations = prostrations)

    @Test
    fun countsGetACommaBetweenTheThousands() {
        assertEquals("7", formatCount(7))
        assertEquals("999", formatCount(999))
        assertEquals("1,000", formatCount(1_000))
        assertEquals("6,144", formatCount(6_144))
        assertEquals("77,433", formatCount(77_433))
        assertEquals("1,234,567", formatCount(1_234_567))
    }

    @Test
    fun theSheetCarriesTheFactsInTheGroupsAndTheOrderTheyAreShown() {
        val sheet = facts().sheet()

        assertEquals(listOf("Ayat", "Words", "Rukus"), sheet.counts.map { it.label })
        assertEquals(listOf("206", "3,345", "24"), sheet.counts.map { it.value })
        assertEquals(listOf(listOf("Revealed in", "Order of revelation"), listOf("Juz", "Mushaf pages")), sheet.pairs.map { pair -> pair.map { it.label } })
        assertEquals(listOf(listOf("Makkah", "39 of 114"), listOf("8 to 9", "151 to 176")), sheet.pairs.map { pair -> pair.map { it.value } })
        assertEquals(Fact("Prostration", "None"), sheet.prostration)
    }

    @Test
    fun aSurahInOneJuzNamesItOnce() {
        assertEquals("8", facts(firstJuz = 8, lastJuz = 8).sheet().pairs.flatten().first { it.label == "Juz" }.value)
    }

    @Test
    fun prostrationsNameTheirAyahAndSayWhatTheSourceCallsThemOnePlaceToALine() {
        val sheet = facts(listOf(Sajdah(AyahRef(7, 206), obligatory = false), Sajdah(AyahRef(7, 1), obligatory = true))).sheet()

        assertEquals("Ayah 206 (recommended)\nAyah 1 (obligatory)", sheet.prostration.value)
    }
}
