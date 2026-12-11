package com.example.quran.core.settings

/** How many recent searches are kept. Older ones fall off the end. */
const val MAX_RECENT_SEARCHES = 8

/**
 * The recent searches (feature N8) after [query] was searched: it goes first, and the same words typed earlier, in
 * any letter case, are not kept twice. Spaces around it are not part of it. A blank query changes nothing.
 */
fun List<String>.withSearch(query: String): List<String> {
    val clean = query.trim()
    if (clean.isEmpty()) return this
    return (listOf(clean) + filterNot { it.equals(clean, ignoreCase = true) }).take(MAX_RECENT_SEARCHES)
}
