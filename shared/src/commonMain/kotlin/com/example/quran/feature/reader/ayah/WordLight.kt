package com.example.quran.feature.reader.ayah

import com.example.quran.core.model.text.ArabicScript
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.Quran
import com.example.quran.core.audio.LitWord

/**
 * The word of the ayah that is recited now, for the text of that ayah. [lit] is read while the text is drawn, so only this ayah is drawn again when the word moves on.
 * [skip] is the number of words at the start of the shown text that the word times do not count: the Bismillah that the Madani text carries in the first ayah of a surah,
 * which the source times on its own.
 */
class WordLight(val skip: Int, val lit: () -> LitWord?)

/** How many words of the first ayah of a surah are the Bismillah that the Madani text carries there: the word times count it apart, so [WordLight.skip] leaves them out. Zero for the other scripts. */
internal fun bismillahWords(quran: Quran, script: ArabicScript): Int =
    if (script.bismillahInFirstAyah) wordRanges(quran.arabicIn(script).ayah(AyahRef(1, 1))).size else 0

/** Whether the text of this ayah may begin with the Bismillah: the first ayah of every surah but 1, where it is the ayah itself, and 9, which has none. */
internal val AyahRef.mayCarryBismillah: Boolean get() = ayah == 1 && surah != 1 && surah != 9

/**
 * Where each word of [text] is, as ranges of characters, the first [skip] words left out. A word is what stands between two spaces and holds a letter; a pause sign or an
 * ayah sign standing alone between spaces is no word, and the source of the word times does not count it either (checked against our texts, Code/Development/Assets/Reciters/Qud/word_check.py).
 * The text is only read here: the reader colours a range of it and never changes a character.
 */
fun wordRanges(text: String, skip: Int = 0): List<IntRange> {
    val ranges = mutableListOf<IntRange>()
    var start = 0
    while (start <= text.length) {
        val space = text.indexOf(' ', start).let { if (it < 0) text.length else it }
        if (space > start && (start until space).any { text[it].isLetter() }) ranges += start until space
        start = space + 1
    }
    return ranges.drop(skip)
}

/**
 * The characters of the lit word in [text], or null when no word of this text is lit or when the text does not count as many words as the word times do (then only the
 * ayah is marked, never a word on a guess). [offset] is where [text] begins in the whole ayah, for the last word that is set on a line of its own.
 */
fun litRange(text: String, whole: List<IntRange>, word: LitWord?, offset: Int = 0): IntRange? {
    if (word == null || whole.size != word.words) return null
    val range = whole[word.word - 1]
    val inText = (range.first - offset)..(range.last - offset)
    return inText.takeIf { it.first >= 0 && it.last < text.length }
}
