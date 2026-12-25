package com.example.quran.core.model.text

/** The kinds of markup the Tanzil translation files carry inside their text (the transliteration underlines and bolds letters). */
enum class TextMark { Underline, Bold, Italic }

/** [mark] covers the characters from [start] up to, not including, [end] of [MarkedText.plain]. */
data class MarkedSpan(val mark: TextMark, val start: Int, val end: Int)

/** A line of a translation read as its letters ([plain]) and the [marks] drawn over them. */
class MarkedText(val plain: String, val marks: List<MarkedSpan>)

/**
 * Reads the markup that a translation file holds inside its lines (feature S9): `<u>a</U>` underlines, `<b>l</B>` bolds, `<i>` italicizes and
 * `<strong>` bolds, in either case. The file itself is never changed: its lines stay as imported, and this only says which letters carry which
 * mark, so a screen can draw the mark instead of printing the tag. The letters between the tags are the translation's own, untouched.
 * Any other tag, a `<` that never closes, a closing tag that does not match or a tag left open is an error, so a file with markup this does not know
 * stops the app and the tests instead of being shown wrongly. A `>` that closes no tag is a letter of the text like any other (one translation has it).
 */
object Markup {
    /** True when [raw] opens a tag anywhere, which is the case for the lines worth parsing. */
    fun hasMarkup(raw: String): Boolean = '<' in raw

    fun parse(raw: String): MarkedText {
        if (!hasMarkup(raw)) return MarkedText(raw, emptyList())
        val plain = StringBuilder(raw.length)
        val marks = ArrayList<MarkedSpan>()
        // The tags open now, each with where its marked letters begin.
        val open = ArrayList<Pair<TextMark, Int>>()
        var at = 0
        while (at < raw.length) {
            val char = raw[at]
            if (char != '<') {
                plain.append(char)
                at++
                continue
            }
            val close = raw.indexOf('>', at)
            require(close > at) { "A '<' at $at that is never closed" }
            val tag = raw.substring(at + 1, close)
            val closing = tag.startsWith("/")
            val mark = markOf(tag.removePrefix("/").lowercase()) ?: throw IllegalArgumentException("The tag '<$tag>' at $at is not one this app draws")
            if (closing) {
                val last = open.removeLastOrNull() ?: throw IllegalArgumentException("The tag '<$tag>' at $at closes nothing")
                require(last.first == mark) { "The tag '<$tag>' at $at closes a ${last.first} mark" }
                if (plain.length > last.second) marks.add(MarkedSpan(mark, last.second, plain.length))
            } else {
                open.add(mark to plain.length)
            }
            at = close + 1
        }
        require(open.isEmpty()) { "A ${open.last().first} mark is never closed" }
        return MarkedText(plain.toString(), marks.sortedWith(compareBy({ it.start }, { it.end })))
    }

    private fun markOf(name: String): TextMark? = when (name) {
        "u" -> TextMark.Underline
        "b", "strong" -> TextMark.Bold
        "i" -> TextMark.Italic
        else -> null
    }
}
