package com.example.quran.core.data

import com.example.quran.core.model.ArabicFold
import com.example.quran.core.model.Markup
import com.example.quran.core.model.Passages
import com.example.quran.core.model.Quran
import com.example.quran.core.model.RevelationPlace
import com.example.quran.testing.AssetFiles
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Checks the real imported files, read from the assets folder or the provider copies (the Gradle build passes both paths as the
 * system properties quran.assets.dir and quran.providerCopies.dir, and the import step has already proven the shipped files against the manifest).
 *
 * The central promise is tested here: parsing keeps every line exactly as imported. When something differs
 * these tests report where, never the text itself.
 */
class ImportedTextTest {

    private fun read(path: String): String =
        AssetFiles.text(path)

    /** The `sura|aya|text` lines of the file as they are on disk. */
    private fun dataLines(content: String): List<String> =
        content.split('\n').filter { it.isNotEmpty() && !it.startsWith("#") }

    /** The same lines, rebuilt from what the parser kept. */
    private fun rebuild(passages: Passages): List<String> = buildList {
        for (surah in 1..114) passages.surah(surah).forEachIndexed { index, text -> add("$surah|${index + 1}|$text") }
    }

    private fun assertSameLines(expected: List<String>, actual: List<String>, what: String) {
        assertEquals(expected.size, actual.size, "$what: number of lines")
        val firstDifference = expected.indices.firstOrNull { expected[it] != actual[it] }
        assertTrue(firstDifference == null, "$what: line ${firstDifference?.plus(1)} differs from the file")
    }

    @Test
    fun arabicTextIsKeptExactlyAsImported() {
        val content = read("Text/Tanzil/quran-uthmani.txt")
        val parsed = TanzilTextParser.parse(content)
        assertSameLines(dataLines(content), rebuild(parsed.passages), "Arabic text")
        assertEquals(6236, parsed.passages.ayahCount)
    }

    // The Indo-Pak text has no surah and ayah in its file, they come from the structure data. So the promise is: every ayah, in the order of the file, is the text the file has,
    // none lost, moved or changed. The expected texts are read here straight from the JSON, apart from the parser.
    @Test
    fun indoPakTextIsKeptExactlyAsImportedAndNumberedByTheStructure() {
        val metadata = TanzilMetadataParser.parse(read("Text/Tanzil/quran-data.xml"))
        val content = read("Text/KFGQPC/HafsNastaleeq_Ver10.json")
        val fileTexts = Json.parseToJsonElement(content).jsonArray.map { it.jsonArray[0].jsonPrimitive.content }
        val parsed = KfgqpcJsonParser.parse(content, metadata)
        val rebuilt = (1..114).flatMap { parsed.surah(it) }
        assertSameLines(fileTexts, rebuilt, "Indo-Pak text")
        assertEquals(6236, parsed.ayahCount)
        for (surah in metadata.surahs) assertEquals(surah.ayahCount, parsed.surah(surah.number).size, "surah ${surah.number}")
    }

    // The text of QuranWBW.com may only be shown unchanged: every ayah is the bytes of its line after the tab, the signs at its end included. The expected lines are cut here apart from the parser.
    @Test
    fun indoPakTextWithSignsIsKeptExactlyAsImported() {
        val metadata = TanzilMetadataParser.parse(read("Text/Tanzil/quran-data.xml"))
        val content = read("Text/QuranWBW/IP-M-ABA-WA.txt")
        val parsed = KeyedTextParser.parse(content, metadata)
        val rebuilt = metadata.surahs.joinToString("") { surah -> parsed.surah(surah.number).mapIndexed { index, text -> "${surah.number}:${index + 1}\t$text\r\n" }.joinToString("") }
        assertTrue(content == rebuilt, "the Indo-Pak text with signs is not the file again")
        assertEquals(6236, parsed.ayahCount)
    }

    @Test
    fun everyBundledTranslationIsKeptExactlyAsImported() {
        for (id in listOf("en.sahih", "de.aburida", "ur.jalandhry", "en.transliteration")) {
            val content = read("Translations/Tanzil/$id.txt")
            val translation = TranslationParser.parse(id, content)
            assertSameLines(dataLines(content), rebuild(translation.passages), id)
            assertEquals(6236, translation.passages.ayahCount, id)
        }
    }

    // The transliteration marks letters inside its lines (feature S9). Every line must read as markup this app draws, and the letters left
    // when the marks are taken out must be exactly the line without its tags.
    @Test
    fun theTransliterationsMarkupIsReadWithoutLosingALetter() {
        val content = read("Translations/Tanzil/en.transliteration.txt")
        val translation = TranslationParser.parse("en.transliteration", content)
        val tags = Regex("</?(u|b|i|strong)>", RegexOption.IGNORE_CASE)
        var marked = 0
        for (surah in 1..114) {
            translation.passages.surah(surah).forEachIndexed { index, line ->
                val parsed = Markup.parse(line)
                assertEquals(line.replace(tags, ""), parsed.plain, "$surah:${index + 1}: the letters")
                assertEquals(parsed.plain, translation.plain.surah(surah)[index], "$surah:${index + 1}: the plain text")
                parsed.marks.forEach { assertTrue(it.start < it.end && it.end <= parsed.plain.length, "$surah:${index + 1}: a mark lies outside the line") }
                if (parsed.marks.isNotEmpty()) marked++
            }
        }
        assertTrue(marked > 6000, "most lines of the transliteration should carry marks, found $marked")
    }

    @Test
    fun theTranslationsWithoutMarkupNeedNoPlainCopy() {
        for (id in listOf("en.sahih", "de.aburida", "ur.jalandhry")) {
            val translation = TranslationParser.parse(id, read("Translations/Tanzil/$id.txt"))
            assertTrue(translation.plain === translation.passages, "$id has markup, which the reader would then draw and not print")
        }
    }

    @Test
    fun translationFooterNamesItsAuthor() {
        val info = TranslationParser.parse("en.sahih", read("Translations/Tanzil/en.sahih.txt")).info
        assertEquals("English", info.language)
        assertEquals("Saheeh International", info.translator)
    }

    @Test
    fun metadataHasTheStructureOfTheQuran() {
        val metadata = TanzilMetadataParser.parse(read("Text/Tanzil/quran-data.xml"))
        assertEquals(114, metadata.surahs.size)
        assertEquals(30, metadata.juzStarts.size)
        assertEquals(240, metadata.hizbQuarterStarts.size)
        assertEquals(7, metadata.manzilStarts.size)
        assertEquals(556, metadata.rukuStarts.size)
        assertEquals(604, metadata.pageStarts.size)
        assertEquals(15, metadata.sajdahs.size)
        assertEquals(86, metadata.surahs.count { it.revelationPlace == RevelationPlace.Meccan })
        assertEquals(28, metadata.surahs.count { it.revelationPlace == RevelationPlace.Medinan })
        assertEquals(6236, metadata.surahs.sumOf { it.ayahCount })
    }

    @Test
    fun textAndMetadataAgreeOnEverySurah() {
        // The Quran class throws if any surah has a different number of ayat in the two files.
        Quran(
            TanzilMetadataParser.parse(read("Text/Tanzil/quran-data.xml")),
            TanzilTextParser.parse(read("Text/Tanzil/quran-uthmani.txt")).passages,
            TanzilTextParser.parse(read("Text/Tanzil/quran-simple-clean.txt")).passages.map(ArabicFold::fold),
            KfgqpcJsonParser.parse(read("Text/KFGQPC/HafsNastaleeq_Ver10.json"), TanzilMetadataParser.parse(read("Text/Tanzil/quran-data.xml"))),
            KeyedTextParser.parse(read("Text/QuranWBW/IP-M-ABA-WA.txt"), TanzilMetadataParser.parse(read("Text/Tanzil/quran-data.xml"))),
        )
    }
}
