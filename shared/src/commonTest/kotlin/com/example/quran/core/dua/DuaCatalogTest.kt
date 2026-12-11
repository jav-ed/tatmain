package com.example.quran.core.dua

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.model.testMetadata
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The checks that stop a broken duas file. The rows are made up (plain ids, no wording), and the places are only numbers of a made-up Quran with 20 ayat in every surah. */
class DuaCatalogTest {
    private val metadata = testMetadata(ayahCount = 20)

    private val categories = """[{"id":"first","title":"First"},{"id":"second","title":"Second"}]"""
    private val quranRow = """{"id":"a-quran","category":"first","title":"A","quran":["3:2-4"]}"""
    private val sunnahRow = """{"id":"b-sunnah","category":"second","title":"B","arabic":" word ","translation":"words","source":{"collection":"Book","number":"7","grading":"Sound"},"count":3}"""

    private fun file(rows: String, categories: String = this.categories, version: Int = 2) = """{"version":$version,"categories":$categories,"duas":[$rows]}"""

    private fun parse(content: String) = DuaCatalogParser.parse(content, metadata)

    private fun stopsWith(part: String, content: String) {
        val error = assertFailsWith<RuntimeException> { parse(content) }
        assertTrue(part in error.message.orEmpty(), "The message \"${error.message}\" does not say \"$part\"")
    }

    @Test
    fun aFileOfBothKindsIsReadInItsOrderAndFoundByCategoryAndId() {
        val catalog = parse(file("$quranRow,$sunnahRow"))

        assertEquals(listOf("first", "second"), catalog.categories.map { it.id })
        assertEquals(listOf("a-quran", "b-sunnah"), catalog.duas.map { it.id })
        assertEquals(listOf("b-sunnah"), catalog.inCategory("second").map { it.id })
        assertEquals(SavedPassage(AyahRef(3, 2), AyahRef(3, 4)), (catalog.dua("a-quran") as Dua.FromQuran).passages.single())
    }

    // A dua the provider groups under one name holds several passages, kept in the order of the file; each one is checked against its surah.
    @Test
    fun aDuaOfSeveralPassagesKeepsTheirOrderAndEachIsChecked() {
        val several = """{"id":"a-quran","category":"first","title":"A","quran":["3:9","3:2-4","2:20"]}"""
        val dua = parse(file("$several,$sunnahRow")).dua("a-quran") as Dua.FromQuran
        assertEquals(listOf("3:9", "3:2-4", "2:20"), dua.passages.map { it.toString() })

        stopsWith("has 20 ayat", file("""{"id":"a-quran","category":"first","title":"A","quran":["3:9","3:19-21"]}, $sunnahRow"""))
        stopsWith("has no passage", file("""{"id":"a-quran","category":"first","title":"A","quran":[]}, $sunnahRow"""))
    }

    // The wording of a dua of the Sunnah is shown as the source gives it, like every text of the app: no trimming.
    @Test
    fun theWordingOfTheSunnahIsKeptExactlyAsTheFileHasIt() {
        val dua = parse(file("$quranRow,$sunnahRow")).dua("b-sunnah") as Dua.FromSunnah

        assertEquals(" word ", dua.arabic)
        assertEquals(DuaSource("Book", "7", "Sound"), dua.source)
        assertEquals(3, dua.count)
        assertEquals(Origin.Provider, dua.origin)
    }

    // The Quran text boundary: a dua from the Quran never carries text of its own.
    @Test
    fun aDuaFromTheQuranThatCarriesTextStopsTheLoad() {
        stopsWith("holds only its place", file("""{"id":"a-quran","category":"first","title":"A","quran":["3:2"],"arabic":"x"}, $sunnahRow"""))
    }

    @Test
    fun aPassageThatLeavesItsSurahStopsTheLoad() {
        stopsWith("has 20 ayat", file("""{"id":"a-quran","category":"first","title":"A","quran":["3:19-21"]}, $sunnahRow"""))
    }

    @Test
    fun aDuaOfTheSunnahWithNoSourceStopsTheLoad() {
        stopsWith("neither a place in the Quran nor a source", file("""$quranRow,{"id":"b-sunnah","category":"second","title":"B","arabic":"w","count":1}"""))
    }

    @Test
    fun aFileThatDoesNotAddUpStopsTheLoadWithTheNameOfTheProblem() {
        stopsWith("used 2 times", file("$quranRow,$quranRow,$sunnahRow"))
        stopsWith("which the file does not have", file("""$quranRow,{"id":"c","category":"nowhere","title":"C","quran":["3:1"]},$sunnahRow"""))
        stopsWith("has no dua", file(quranRow))
        stopsWith("version 1", file("$quranRow,$sunnahRow", version = 1))
        stopsWith("not in the expected form", file("$quranRow,$sunnahRow").replace("\"version\"", "\"extra\":1,\"version\""))
    }

    // The list of a provider and the list of ours are joined by the caller after each was checked on its own; an id in both stops the load and names both.
    @Test
    fun anIdInBothAProvidersListAndOursStopsTheLoadNamingBoth() {
        val providers = parse(file("$quranRow,$sunnahRow"))
        val ours = Dua.FromSunnah("a-quran", "second", "Same id", "w", "plain", null, DuaSource("Book", "1"), null, Origin.Ours)

        val error = assertFailsWith<RuntimeException> { DuaCatalog(providers.categories, providers.duas + ours, metadata) }
        assertTrue("a dua of the provider's list and a dua of ours" in error.message.orEmpty(), "The message \"${error.message}\" does not name both")
    }
}
