package com.example.quran.core.search.translation

import kotlin.text.CharCategory

/** A match-only key with a projection onto UTF-16 ranges of the unchanged original string. Built only for the bounded hit list. */
class SearchText private constructor(val key: String, private val starts: IntArray, private val ends: IntArray) {
    /** Every occurrence, including a decomposed accent or an expanded letter, marks its whole original cluster. */
    fun ranges(words: List<String>): List<IntRange> {
        require(words.isNotEmpty() && words.none { it.isEmpty() }) { "Translation highlighting needs nonempty folded words" }
        val found = mutableListOf<IntRange>()
        for (word in words) {
            var from = 0
            while (true) {
                val at = key.indexOf(word, from)
                if (at < 0) break
                found.add(starts[at] until ends[at + word.length - 1])
                from = at + word.length
            }
        }
        val joined = mutableListOf<IntRange>()
        for (range in found.sortedBy { it.first }) {
            val last = joined.lastOrNull()
            if (last != null && range.first <= last.last + 1) {
                joined[joined.lastIndex] = last.first..maxOf(last.last, range.last)
            } else joined.add(range)
        }
        return joined
    }

    companion object {
        fun from(original: String): SearchText {
            val key = StringBuilder(original.length)
            var starts = IntArray(original.length)
            var ends = IntArray(original.length)
            var start = 0
            while (start < original.length) {
                var end = start + scalarWidth(original, start)
                while (end < original.length && (isSearchMark(original[end]) || original[end].category == CharCategory.FORMAT)) {
                    end += scalarWidth(original, end)
                }
                val clusterStart = start
                val clusterEnd = end
                fun append(character: Char) {
                    if (character != ' ' || (key.isNotEmpty() && key.last() != ' ')) {
                        if (key.length == starts.size) {
                            val capacity = maxOf(8, starts.size * 2)
                            starts = starts.copyOf(capacity)
                            ends = ends.copyOf(capacity)
                        }
                        starts[key.length] = clusterStart
                        ends[key.length] = clusterEnd
                        key.append(character)
                    }
                }
                // ASCII is already decomposed; avoid substring and platform normalizer calls for its one-scalar clusters.
                if (end == start + 1 && original[start] <= '\u007f') {
                    appendSearchKey(original, start, end) { append(it) }
                } else {
                    appendSearchKey(decomposeSearchKey(original.substring(start, end))) { append(it) }
                }
                start = end
            }
            // Ranges index only the key's characters; unused capacity needs no second pair of temporary arrays.
            return SearchText(key.toString(), starts, ends)
        }
    }
}
