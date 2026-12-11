package com.example.quran.feature.reader.ayah

/**
 * An ayah cut before its last word: [head] is everything up to and including the space there, [tail] is the last word (with the end sign after it, when the text has one).
 * `head + tail` is the imported text again, character for character, which a test checks for every ayah.
 */
class LastWordSplit(val head: String, val tail: String)

/**
 * Cuts [text] before its last word, so the reader can move that word down together with the ayah marker when the
 * marker would otherwise stand alone on a new line. Returns null for text with a single word, which has no place to cut.
 * Nothing is removed, added or changed: it only says where the cut is.
 *
 * [endsAyah] says that the text closes with its own end sign (ArabicScript.endsAyah), which stands after a last space of its own: the cut is then before the word in front of the sign.
 */
fun splitBeforeLastWord(text: String, endsAyah: Boolean = false): LastWordSplit? {
    val lastSpace = text.lastIndexOf(' ')
    val space = if (endsAyah && lastSpace > 0) text.lastIndexOf(' ', lastSpace - 1) else lastSpace
    if (space < 0 || space == text.lastIndex) return null
    return LastWordSplit(head = text.substring(0, space + 1), tail = text.substring(space + 1))
}
