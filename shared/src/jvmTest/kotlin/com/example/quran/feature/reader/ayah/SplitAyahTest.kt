package com.example.quran.feature.reader.ayah

import com.example.quran.core.data.KeyedTextParser
import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.data.TanzilTextParser
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** The two pieces the reader shows when the marker would stand alone must be the imported text again. */
class SplitAyahTest {
    @Test
    fun theTwoPiecesOfEveryAyahAreTheImportedTextAgain() {
        val assets = File(System.getProperty("quran.assets.dir"))
        val arabic = TanzilTextParser.parse(File(assets, "Text/Tanzil/quran-uthmani.txt").readBytes().decodeToString(throwOnInvalidSequence = true)).passages
        var singleWordAyahs = 0
        for (surah in 1..114) {
            arabic.surah(surah).forEachIndexed { index, text ->
                val split = splitBeforeLastWord(text)
                if (split == null) {
                    singleWordAyahs++
                    return@forEachIndexed
                }
                assertTrue(split.head + split.tail == text, "the pieces of ${surah}:${index + 1} are not the imported text")
                assertTrue(split.tail.isNotEmpty() && ' ' !in split.tail, "the last word of ${surah}:${index + 1} is not one word")
            }
        }
        // Ayat of a single word exist (the letters at the start of some surahs), and they are left whole.
        assertTrue(singleWordAyahs > 0, "no single word ayah was found, the check no longer covers them")
    }

    // A text that closes the ayah with its own end sign keeps the sign with the last word: one space in the tail, the one in front of the sign.
    @Test
    fun theEndSignOfATextThatHasOneStaysWithTheLastWord() {
        val assets = File(System.getProperty("quran.assets.dir"))
        fun read(path: String) = File(assets, path).readBytes().decodeToString(throwOnInvalidSequence = true)
        val arabic = KeyedTextParser.parse(read("Text/QuranWBW/IP-M-ABA-WA.txt"), TanzilMetadataParser.parse(read("Text/Tanzil/quran-data.xml")))
        for (surah in 1..114) {
            arabic.surah(surah).forEachIndexed { index, text ->
                val split = splitBeforeLastWord(text, endsAyah = true) ?: return@forEachIndexed
                assertTrue(split.head + split.tail == text, "the pieces of ${surah}:${index + 1} are not the imported text")
                assertTrue(split.tail.count { it == ' ' } == 1, "the end sign of ${surah}:${index + 1} does not stand with one word")
            }
        }
    }
}
