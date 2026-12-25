package com.example.quran.feature.surahlist.search.match

import com.example.quran.core.data.TanzilTextParser
import com.example.quran.core.model.text.ArabicFold
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.text.Passages
import com.example.quran.core.model.SURAH_COUNT
import com.example.quran.testing.AssetFiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The Arabic search (N4) on the real imported files. Every query is made from the files themselves, none is typed here, because the text of
 * the Quran is never typed into code. A failure names ayat, never a piece of the text.
 */
class ArabicSearchTest {
    private fun read(path: String) = TanzilTextParser.parse(AssetFiles.text(path)).passages

    private val uthmani = read("Text/Tanzil/quran-uthmani.txt")
    private val simple = read("Text/Tanzil/quran-simple.txt")
    private val searchText = read("Text/Tanzil/quran-simple-clean.txt").map(ArabicFold::fold)

    private fun ref(surah: Int, ayah: Int) = AyahRef(surah, ayah)

    @Test
    fun backgroundSearchKeepsTheTotalAndOrderOfLimitedHits() = kotlinx.coroutines.runBlocking {
        val query = simple.ayah(ref(1, 2)).split(' ').first()
        val expected = searchArabic(searchText, query, 3)
        val actual = searchArabicAsync(searchText, query, 3)
        assertEquals(expected.total, actual.total)
        assertEquals(expected.hits.map { it.ref }, actual.hits.map { it.ref })
    }

    @Test
    fun aWordTypedWithItsVowelsFindsTheAyahItIsIn() {
        // From every 20th ayah the simple script's own words, with all their marks, are searched: the ayah must be among the results.
        var checked = 0
        for (surah in 1..SURAH_COUNT) {
            val ayahs = simple.surah(surah)
            for (index in ayahs.indices step 20) {
                val word = ayahs[index].split(' ').filter { ArabicFold.fold(it).length >= 2 }.maxByOrNull { it.length } ?: continue
                val found = searchArabic(searchText, word, Int.MAX_VALUE)
                assertTrue(found.hits.any { it.ref == ref(surah, index + 1) }, "Searching a word of $surah:${index + 1} did not find it")
                checked++
            }
        }
        assertTrue(checked > 300, "only $checked ayat were tried")
    }

    @Test
    fun theLimitCutsTheListButNotTheCount() {
        val word = simple.ayah(ref(1, 2)).split(' ').first()
        val all = searchArabic(searchText, word, Int.MAX_VALUE)
        val few = searchArabic(searchText, word, 3)
        assertEquals(all.total, few.total)
        assertEquals(3, few.hits.size)
        assertEquals(all.hits.take(3).map { it.ref }, few.hits.map { it.ref })
        // The ayat come in the order of the Quran.
        assertEquals(all.hits.map { it.ref }.sortedWith(compareBy({ it.surah }, { it.ayah })), all.hits.map { it.ref })
    }

    @Test
    fun everyTypedWordHasToBeInTheAyah() {
        val words = simple.ayah(ref(2, 255)).split(' ')
        val one = searchArabic(searchText, words[0], Int.MAX_VALUE)
        val two = searchArabic(searchText, words[0] + " " + words[words.size / 2], Int.MAX_VALUE)
        assertTrue(two.total <= one.total)
        assertTrue(two.hits.any { it.ref == ref(2, 255) })
    }

    @Test
    fun aQueryIsArabicOnlyWithAnArabicLetterAndTwoLetters() {
        assertTrue(isArabicQuery("بب"))
        assertTrue(isArabicQuery("بَ ب"))
        assertFalse(isArabicQuery("ب"))
        assertFalse(isArabicQuery("بَ"))
        assertFalse(isArabicQuery("mercy"))
        assertFalse(isArabicQuery("2:34"))
        assertFalse(isArabicQuery(""))
    }

    // The queries of the highlight tests: from the first, the middle and the last word of every ayah that has as many words in the Uthmani
    // script as in the clean script, so that the word each stands for is known without a guess: the same place. Each gives what was
    // typed, the ayah, and the words the highlight must land on.
    private class Query(val name: String, val shown: String, val form: String, val typed: String, val expected: List<IntRange>)

    private fun queriesWithKnownWords(): List<Query> {
        val queries = ArrayList<Query>()
        for (surah in 1..SURAH_COUNT) {
            for ((index, form) in searchText.surah(surah).withIndex()) {
                val shown = uthmani.surah(surah)[index]
                val shownWords = lettersWords(shown)
                val formWords = form.split(' ')
                if (shownWords.size != formWords.size) continue
                for (wordIndex in listOf(0, formWords.size / 2, formWords.size - 1).distinct()) {
                    val typed = formWords[wordIndex]
                    queries.add(Query("$surah:${index + 1}#$wordIndex", shown, form, typed, formWords.indices.filter { formWords[it].contains(typed) }.map { shownWords[it] }))
                }
            }
        }
        return queries
    }

    @Test
    fun theHighlightFindsTheShownWordOfEveryAyahWhereTheScriptsHaveTheSameWords() {
        val queries = queriesWithKnownWords()
        assertTrue(queries.size > 15000, "only ${queries.size} queries")
        val wrong = queries.filter { arabicHighlight(it.shown, it.form, listOf(it.typed)) != joinRanges(it.expected) }
        assertTrue(wrong.isEmpty(), "These highlighted other words than they should: ${wrong.take(20).map { it.name }}")
    }

    @Test
    fun theLetterLineUpAloneAlsoFindsThemExceptWhereTheSpellingDiffersMost() {
        // The line-up that is used where the word counts differ is tried on the ayat where the answer is known. A word that the Uthmani
        // script spells with two letters more or less than the clean script may take its neighbour's border: that happens for 4 in 17,000.
        val queries = queriesWithKnownWords()
        val wrong = queries.filter { query ->
            val form = query.form
            val matches = ArrayList<IntRange>()
            var from = 0
            while (true) {
                val at = form.indexOf(query.typed, from)
                if (at < 0) break
                matches.add(at until at + query.typed.length)
                from = at + query.typed.length
            }
            joinRanges(highlightByLetters(query.shown, form, matches, lettersWords(query.shown))) != joinRanges(query.expected)
        }
        assertTrue(wrong.size * 1000 <= queries.size, "${wrong.size} of ${queries.size} queries landed on other words: ${wrong.take(20).map { it.name }}")
    }

    @Test
    fun whereTheWordCountsDifferTheFirstAndTheLastWordStillLandOnTheEnds() {
        var checked = 0
        val wrong = ArrayList<String>()
        for (surah in 1..SURAH_COUNT) {
            for ((index, form) in searchText.surah(surah).withIndex()) {
                val shown = uthmani.surah(surah)[index]
                val shownWords = lettersWords(shown)
                val formWords = form.split(' ')
                if (shownWords.size == formWords.size) continue
                checked++
                val first = arabicHighlight(shown, form, listOf(formWords.first())).firstOrNull()
                val last = arabicHighlight(shown, form, listOf(formWords.last())).lastOrNull()
                // A one-letter slip of the line-up may move a highlight to the next word at most, never across the ayah.
                if (first == null || first.first != shownWords.first().first) wrong.add("$surah:${index + 1} first")
                if (last == null || last.last != shownWords.last().last) wrong.add("$surah:${index + 1} last")
            }
        }
        assertTrue(checked > 100, "only $checked ayat have different word counts")
        // The line-up is a guess where the spelling differs, so a few ends may be off by a word: no more than 2 in 100.
        assertTrue(wrong.size * 50 <= checked, "${wrong.size} ends of $checked ayat are off: ${wrong.take(20)}")
    }

    @Test
    fun anAlignmentOfTwoEqualLettersPairsThemOneToOne() {
        assertEquals(listOf(0, 1, 2), alignLetters("abc".toCharArray(), "abc".toCharArray()).toList())
        // A letter the clean side lacks (the shown text has an extra one) is skipped, a letter the shown side lacks is held at the one before.
        assertEquals(listOf(0, 2, 3), alignLetters("abxcd".toCharArray().let { charArrayOf('a', 'x', 'c', 'd') }, "acd".toCharArray()).toList())
        assertEquals(listOf(0, 0, 1), alignLetters("ac".toCharArray(), "abc".toCharArray()).toList())
    }

    // The words of a shown ayah that hold letters, each as its range in the text. Signs that stand alone between two spaces are no word.
    private fun lettersWords(shown: String): List<IntRange> {
        val words = ArrayList<IntRange>()
        var start = 0
        for (token in shown.split(' ')) {
            if (token.any { ArabicFold.foldLetter(it) != null }) words.add(start until start + token.length)
            start += token.length + 1
        }
        return words
    }
}
