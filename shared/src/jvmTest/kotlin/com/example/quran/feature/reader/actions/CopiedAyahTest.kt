package com.example.quran.feature.reader.actions

import com.example.quran.core.app.AppState
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.design.typography.ArabicFont
import com.example.quran.core.model.text.QuranTextState
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.feature.reader.share.passageCardContent
import com.example.quran.testing.ReadingText
import kotlinx.coroutines.runBlocking
import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.data.TanzilTextParser
import com.example.quran.core.data.TranslationParser
import com.example.quran.core.model.text.ArabicScript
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

    // Exercise the real reader paths. A style change must never export font-specific signs as plain text.
    @Test
    fun plainTextAndStandaloneOpeningsUseTanzilWhileCardsKeepTheReadersStyle() = runBlocking {
        val repository = QuranRepository(ReadingText.shared)
        val metadata = repository.loadMetadata()
        val quran = repository.loadQuran(metadata, repository.readingPack(metadata))
        val tanzil = TanzilTextParser.parse(read("Text/Tanzil/quran-uthmani.txt")).passages
        val opening = tanzil.ayah(AyahRef(1, 1))
        assertTrue(quran.bismillah == opening, "The standalone opening differs from the imported Tanzil ayah")
        assertTrue(ArabicFont.fromSaved("HafsNastaleeq") == ArabicFont.AlQuranNeo)
        for (font in ArabicFont.choices) {
            val state = AppState.Ready(
                metadata, QuranTextState.Available(quran), ReadingSettings(arabicFont = font, translationId = null),
                emptyList(), null, emptyMap(), null, emptySet(), emptyList(), false, null,
            )
            for (number in 1..114) {
                val expected = if (font == ArabicFont.AlQuranNeo && number != 1 && number != 9) opening else null
                assertTrue(quran.cardBismillah(font.script, number) == expected, "Unexpected opening for $font in surah $number")
            }
            for (passage in listOf(SavedPassage.parse("2:34"), SavedPassage.parse("2:34-36"))) {
                val refs = (passage.first.ayah..passage.last.ayah).map { AyahRef(passage.surah, it) }
                val plain = passageText(state, quran, passage)
                assertTrue(plain.startsWith(refs.joinToString("\n\n") { tanzil.ayah(it) } + "\n\n"), "Plain text differs for $font at $passage")
                assertTrue(plain.contains(ArabicScript.Madani.source), "Tanzil credit missing for $font")
                val card = passageCardContent(state, quran, passage)
                val edition = if (font == ArabicFont.AlQuranNeo) quran.arabicIndoPakSigns else tanzil
                assertTrue(card.ayahs.map { it.arabic } == refs.map { edition.ayah(it) }, "Image text differs for $font at $passage")
                assertTrue(card.arabicSource == font.script.source, "Image credit differs for $font")
            }
        }
    }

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
