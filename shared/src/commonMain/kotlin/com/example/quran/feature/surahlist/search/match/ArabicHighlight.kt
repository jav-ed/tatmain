package com.example.quran.feature.surahlist.search.match

import com.example.quran.core.model.text.ArabicFold

/**
 * Where the typed words stand in the Arabic text the reader sees, as character ranges for highlighting: the whole word of the text that
 * holds each typed word, joined where they touch. The text itself is never changed, the ranges only say what to color.
 *
 * The search looks in Tanzil's clean script and the reader sees the Uthmani script, which spells some words differently. Where both
 * have the same number of words (all but 363 ayat) the n-th word of one is the n-th word of the other. Where they do not, the letters of
 * the two are lined up, like a diff does, and each match in the clean script is carried over to the letters of the shown text. Where the
 * spelling differs the line-up may be off by a letter and so by a word at a border, but never by more.
 *
 * [shown] is the ayah as imported, [form] the folded clean script of the same ayah, [words] the typed words, folded.
 */
fun arabicHighlight(shown: String, form: String, words: List<String>): List<IntRange> {
    val matches = matchesIn(form, words)
    if (matches.isEmpty()) return emptyList()
    val shownWords = wordsWithLetters(shown)
    if (shownWords.isEmpty()) return emptyList()
    // A match never holds a space, so the number of spaces before it is the number of the word it is in.
    val sameWords = shownWords.size == form.count { it == ' ' } + 1
    val ranges = if (sameWords) highlightByWordNumber(form, matches, shownWords) else highlightByLetters(shown, form, matches, shownWords)
    return joinRanges(ranges)
}

/** The places of the typed words in the form: every one of them, where they stand in it. */
private fun matchesIn(form: String, words: List<String>): List<IntRange> {
    val matches = ArrayList<IntRange>()
    for (word in words) {
        var from = 0
        while (true) {
            val at = form.indexOf(word, from)
            if (at < 0) break
            matches.add(at until at + word.length)
            from = at + word.length
        }
    }
    return matches
}

/** The words of a shown ayah that hold a letter, each as its range in the text. A sign that stands alone between two spaces is no word. */
private fun wordsWithLetters(shown: String): List<IntRange> {
    val words = ArrayList<IntRange>()
    var start = 0
    for (token in shown.split(' ')) {
        if (token.any { ArabicFold.foldLetter(it) != null }) words.add(start until start + token.length)
        start += token.length + 1
    }
    return words
}

internal fun highlightByWordNumber(form: String, matches: List<IntRange>, shownWords: List<IntRange>): List<IntRange> =
    matches.map { match -> shownWords[form.take(match.first).count { it == ' ' }] }

internal fun highlightByLetters(shown: String, form: String, matches: List<IntRange>, shownWords: List<IntRange>): List<IntRange> {
    // The letters of both texts, without spaces. For the shown text each letter also knows the word it is in.
    val formLetters = CharArray(form.count { it != ' ' })
    val formOrdinal = IntArray(form.length) // the number of the letter at each position of the form
    var count = 0
    for ((i, ch) in form.withIndex()) {
        if (ch != ' ') formLetters[count++] = ch
        formOrdinal[i] = count - 1
    }
    val shownLetters = StringBuilder()
    val letterWord = ArrayList<IntRange>()
    for (word in shownWords) {
        for (i in word) {
            val letter = ArabicFold.foldLetter(shown[i]) ?: continue
            shownLetters.append(letter)
            letterWord.add(word)
        }
    }
    val partner = alignLetters(shownLetters.toString().toCharArray(), formLetters)
    return matches.map { match ->
        val first = partner[formOrdinal[match.first]]
        val last = partner[formOrdinal[match.last]]
        letterWord[first].first..letterWord[maxOf(first, last)].last
    }
}

/**
 * For every letter of [b] the index of the letter of [a] it stands for. Letters that have no counterpart take the nearest one before,
 * or the first of [a] at the very start. It is the edit distance with a path back: a letter that is the same costs nothing, one that
 * differs costs one, and a letter that only one side has costs one.
 */
internal fun alignLetters(a: CharArray, b: CharArray): IntArray {
    val rows = a.size + 1
    val columns = b.size + 1
    // The move that led to each cell: 0 both letters belong together, 1 a letter of [a] has no partner, 2 a letter of [b] has none.
    val move = ByteArray(rows * columns)
    var previous = IntArray(columns) { it }
    var current = IntArray(columns)
    for (j in 1 until columns) move[j] = MOVE_ONLY_B
    for (i in 1 until rows) {
        current[0] = i
        move[i * columns] = MOVE_ONLY_A
        for (j in 1 until columns) {
            val together = previous[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1
            val onlyA = previous[j] + 1
            val onlyB = current[j - 1] + 1
            val best = minOf(together, onlyA, onlyB)
            current[j] = best
            move[i * columns + j] = when (best) {
                together -> MOVE_TOGETHER
                onlyA -> MOVE_ONLY_A
                else -> MOVE_ONLY_B
            }
        }
        val swap = previous
        previous = current
        current = swap
    }

    val partner = IntArray(b.size) { -1 }
    var i = a.size
    var j = b.size
    while (i > 0 || j > 0) {
        when (move[i * columns + j]) {
            MOVE_TOGETHER -> {
                partner[j - 1] = i - 1
                i--
                j--
            }
            MOVE_ONLY_A -> i--
            else -> j--
        }
    }
    var last = 0
    for (k in partner.indices) {
        if (partner[k] < 0) partner[k] = last else last = partner[k]
    }
    return partner
}

private const val MOVE_TOGETHER: Byte = 0
private const val MOVE_ONLY_A: Byte = 1
private const val MOVE_ONLY_B: Byte = 2
