package com.example.quran.core.model.text

import com.example.quran.testing.AssetFiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The folding the Arabic search compares with (N4). Written with code points, never with the text of the Quran. */
class ArabicFoldTest {
    @Test
    fun voweledAndBareLettersFoldToTheSame() {
        val beh = "ب"
        // Beh with fatha, beh with shadda and kasra: the marks fall away.
        assertEquals(beh + beh, ArabicFold.fold("$behَ$behِّ"))
        // The dagger alef (U+0670), the small high marks (U+06DA, U+06D6) and the tatweel are no letters.
        assertEquals(beh + beh, ArabicFold.fold("$behٰـ$behۚۖ"))
    }

    @Test
    fun theWaysToTypeAnAlefAreOneLetter() {
        val alef = "ا"
        // Plain, madda, hamza above, hamza below and the alef wasla of the Uthmani script.
        assertEquals(alef.repeat(5), ArabicFold.fold("اآأإٱ"))
    }

    @Test
    fun persianAndUrduKeyboardsFindTheSameWordsAsAnArabicOne() {
        // Yeh: Arabic yeh, alef maqsura, Persian yeh, yeh with hamza, Urdu yeh barree.
        assertEquals("ي".repeat(5), ArabicFold.fold("يىیئے"))
        // Kaf: Arabic kaf, Persian keheh, swash kaf.
        assertEquals("ك".repeat(3), ArabicFold.fold("كکڪ"))
        // Heh: Arabic heh, teh marbuta, Urdu heh goal and heh doachashmee, heh with yeh above.
        assertEquals("ه".repeat(5), ArabicFold.fold("هةہھۂ"))
        // Waw with hamza.
        assertEquals("وو", ArabicFold.fold("وؤ"))
    }

    @Test
    fun wordsAreKeptApartByOneSpace() {
        val a = "ا"
        val b = "ب"
        assertEquals("$a $b", ArabicFold.fold("  $a \n\t $b  "))
        // A word that is only marks leaves no word, and so no extra space.
        assertEquals("$a $b", ArabicFold.fold("$a ۚ $b"))
        assertEquals("", ArabicFold.fold(" َ 12 "))
    }

    @Test
    fun joinersAndDigitsTakeNoPart() {
        assertEquals("بب", ArabicFold.fold("ب‌‍ب١٢"))
    }

    @Test
    fun anArabicQueryNeedsTwoLettersOfTheArabicScript() {
        assertTrue(ArabicFold.isArabicLetter('ب'))
        assertTrue(ArabicFold.isArabicLetter('ک'))
        assertFalse(ArabicFold.isArabicLetter('b'))
        assertFalse(ArabicFold.isArabicLetter('َ'))
    }

    @Test
    fun theCleanScriptIsTheSimpleScriptWithoutItsMarks() {
        // This is what lets a text typed with its vowels (the simple script) find the clean index: both fold to the same letters, in all 6236 ayat.
        val simple = read("Text/Tanzil/quran-simple.txt")
        val clean = read("Text/Tanzil/quran-simple-clean.txt")
        assertEquals(6236, clean.size)
        assertEquals(simple.keys, clean.keys)
        val different = clean.keys.filter { ArabicFold.fold(simple.getValue(it)) != ArabicFold.fold(clean.getValue(it)) }
        assertTrue(different.isEmpty(), "These ayat fold differently: $different")
    }

    // The ayah lines of a Tanzil file as "surah:ayah" to text, comment lines left out.
    private fun read(path: String): Map<String, String> =
        AssetFiles.text(path).lines().filter { it.isNotEmpty() && !it.startsWith("#") }
            .associate { line -> val (surah, ayah, text) = line.split('|', limit = 3); "$surah:$ayah" to text }
}
