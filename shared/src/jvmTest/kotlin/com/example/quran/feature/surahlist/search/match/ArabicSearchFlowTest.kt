package com.example.quran.feature.surahlist.search.match

import androidx.compose.ui.test.ExperimentalTestApi
import com.example.quran.FlowTest
import com.example.quran.core.data.TanzilTextParser
import com.example.quran.core.model.text.ArabicFold
import com.example.quran.core.model.AyahRef
import com.example.quran.testing.AssetFiles
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * An Arabic word typed in the home field lists the ayat that hold it (N4). The word is read from the imported simple script, with its
 * vowel marks as the reader would type it, never typed in the test: the Quran is not typed into code.
 */
@OptIn(ExperimentalTestApi::class)
class ArabicSearchFlowTest : FlowTest() {
    // The build bundles translations and an Arabic-script query is searched in them too (Urdu, N5), so this is the note the app shows when nothing is found.
    // The note that names only the Arabic text is for a phone with no translation installed (SearchResultsSection.nothingFoundAdvice).
    private val nothingFound = "Try another word, or a place like 2:34."

    private fun read(path: String) =
        TanzilTextParser.parse(AssetFiles.text(path)).passages

    private val simple = read("Text/Tanzil/quran-simple.txt")

    @Test
    fun anArabicWordListsTheAyahsThatHoldItWithTheirPlaces() = runApp(newStore()) {
        // The longest word of 2:34 is a rare one, so 2:34 is among the first ayat listed.
        val word = simple.ayah(AyahRef(2, 34)).split(' ').maxByOrNull { ArabicFold.fold(it).length }!!
        searchSurahs(word)
        assertShown("Al-Baqara")
        assertShown("2:34")
        assertMissing(nothingFound)
    }

    @Test
    fun aWordThatIsNotInTheQuranSaysSo() = runApp(newStore()) {
        // Four zah in a row stand in no word of the Quran, which the test proves on the imported text before it relies on it.
        val typed = "ظظظظ"
        assertEquals(0, searchArabic(read("Text/Tanzil/quran-simple-clean.txt").map(ArabicFold::fold), typed, 1).total)
        searchSurahs(typed)
        assertShown(nothingFound)
    }
}
