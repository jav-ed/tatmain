package com.example.quran.feature.reader.actions

import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.data.TanzilTextParser
import com.example.quran.core.data.TranslationParser
import com.example.quran.core.model.ArabicScript
import com.example.quran.core.model.AyahRef
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Copying must hand over the imported text byte for byte. This reads the real files and compares, and when it
 * fails it says which part differs, never the text itself.
 */
class CopiedAyahTest {
    private val assets = File(System.getProperty("quran.assets.dir"))

    private fun read(path: String): String = File(assets, path).readBytes().decodeToString(throwOnInvalidSequence = true)

    @Test
    fun everyCopiedAyahStartsWithTheImportedArabicAndTranslationUnchanged() {
        val metadata = TanzilMetadataParser.parse(read("Text/Tanzil/quran-data.xml"))
        val arabic = TanzilTextParser.parse(read("Text/Tanzil/quran-uthmani.txt")).passages
        val translation = TranslationParser.parse("en.sahih", read("Translations/Tanzil/en.sahih.txt"))
        // Every ayah of the Quran: 6236 short strings, and one wrong byte anywhere shows up.
        for (surah in 1..114) {
            val info = metadata.surah(surah)
            for (ayah in 1..info.ayahCount) {
                val ref = AyahRef(surah, ayah)
                val arabicText = arabic.ayah(ref)
                val translationText = translation.passages.ayah(ref)
                val withBoth = ayahCopyText(info, ayah, arabicText, ArabicScript.Madani.source, translationText, translation.info.name)
                assertTrue(withBoth.startsWith("$arabicText\n$translationText\n\n"), "the copy of $ref changed the Arabic or the translation")
                val arabicOnly = ayahCopyText(info, ayah, arabicText, ArabicScript.Madani.source, null, null)
                assertTrue(arabicOnly.startsWith("$arabicText\n\n"), "the copy of $ref changed the Arabic")
            }
        }
    }
}
