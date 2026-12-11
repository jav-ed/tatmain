package com.example.quran.core.search.translation

import kotlin.text.CharCategory

/** Compatibility decomposition for a disposable search key only. Never write its output back to an imported text. */
internal expect fun decomposeSearchKey(text: String): String

/** Accent, case and keyboard equivalence for matching; the imported string remains the source of display and copying. */
fun translationSearchKey(text: String): String = buildString(text.length) {
    // ASCII is already in NFKD; avoid a platform normalization call for those complete strings too.
    appendSearchKey(if (text.all { it <= '\u007f' }) text else decomposeSearchKey(text)) { character ->
        if (character != ' ' || (isNotEmpty() && last() != ' ')) append(character)
    }
}

/** Punctuation and all Unicode whitespace delimit words; every nonempty word must match. */
fun translationSearchWords(query: String): List<String> = translationSearchKey(query).split(' ').filter { it.isNotEmpty() }.distinct()

// Inline primitive characters: indexing must not allocate a String (or box a Char) for every input character.
internal inline fun appendSearchKey(decomposed: String, start: Int = 0, end: Int = decomposed.length, append: (Char) -> Unit) {
    var offset = start
    while (offset < end) {
        val ch = decomposed[offset]
        // Most normalized Latin text is ASCII. Its categories/case are fixed, so avoid platform Unicode lookups per character.
        if (ch <= '\u007f') {
            when (ch) {
                in 'A'..'Z' -> append((ch.code + 32).toChar())
                in 'a'..'z', in '0'..'9' -> append(ch)
                '\'' -> Unit
                else -> append(' ')
            }
            offset++
            continue
        }
        val width = scalarWidth(decomposed, offset)
        if (width == 2) {
            // Supplementary letters case-map as a whole scalar; neither surrogate is ever highlighted separately.
            for (character in decomposed.substring(offset, offset + width).lowercase()) append(character)
            offset += width
            continue
        }
        when {
            ignoredMark(ch) || ch.category == CharCategory.FORMAT || ch == '\u0640' -> Unit
            ch == '\'' || ch == '\u2018' || ch == '\u2019' || ch == '\u02bc' -> Unit
            ch == 'ß' || ch == 'ẞ' -> { append('s'); append('s') }
            ch == 'ς' -> append('σ')
            // Equivalent keyboard letters only. Urdu bari yeh and do-chashmi heh retain their distinct identities.
            ch == '\u064a' || ch == '\u0649' -> append('\u06cc')
            ch == '\u0643' -> append('\u06a9')
            ch == '\u0647' || ch == '\u06d5' -> append('\u06c1')
            isSearchMark(ch) -> append(ch)
            ch.isLetterOrDigit() -> append(ch.lowercaseChar())
            else -> append(' ')
        }
        offset++
    }
}

// Strip accent/vowel annotation blocks, preserving essential vowel signs in scripts such as Devanagari.
private fun ignoredMark(ch: Char): Boolean = isSearchMark(ch) && (
    ch in '\u0300'..'\u036f' || ch in '\u0591'..'\u05c7' || ch in '\u0610'..'\u061a' ||
        ch in '\u064b'..'\u065f' || ch == '\u0670' || ch in '\u06d6'..'\u06ed' ||
        ch in '\u08d3'..'\u08ff' || ch in '\u1ab0'..'\u1aff' || ch in '\u1dc0'..'\u1dff' || ch in '\ufe20'..'\ufe2f'
    )

internal fun isSearchMark(ch: Char): Boolean = when (ch.category) {
    CharCategory.NON_SPACING_MARK, CharCategory.COMBINING_SPACING_MARK, CharCategory.ENCLOSING_MARK -> true
    else -> false
}

internal fun scalarWidth(text: String, offset: Int): Int =
    if (text[offset].isHighSurrogate() && offset + 1 < text.length && text[offset + 1].isLowSurrogate()) 2 else 1
