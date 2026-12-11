package com.example.quran.feature.surahlist.search.match

import com.example.quran.core.model.QuranMetadata
import com.example.quran.feature.surahlist.BrowseBy

/** A page, juz or ruku the quick jump found: which kind and which number, so the row can say "Juz 5". */
data class PlaceUnit(val kind: BrowseBy, val number: Int)

// p50 and j5 as well as "page 50" and "juz 5": the kind, then the number, with or without a space between. Only pages
// and juz can be asked for by name; the surah names hold no word that starts with these letters followed by a number.
private val UNIT_REQUEST = Regex("^(p|page|j|juz)\\s*(\\d+)$", RegexOption.IGNORE_CASE)

/** The kind and the number the reader asked for with a prefix (p50, j5), or null when the input is not that kind of request. */
fun parseUnitRequest(input: String): PlaceUnit? {
    val match = UNIT_REQUEST.matchEntire(input.trim()) ?: return null
    val kind = if (match.groupValues[1].lowercase().startsWith("p")) BrowseBy.Page else BrowseBy.Juz
    // A number too long for an Int is no page and no juz, so it counts as a request that finds nothing.
    return PlaceUnit(kind, match.groupValues[2].toIntOrNull() ?: 0)
}

/**
 * The page or juz asked for with a prefix, as the place where it begins (N1). A request is answered by itself: a number
 * outside the 604 pages or the 30 juz finds nothing, and the names are not searched for the same input.
 */
fun findUnitTarget(input: String, metadata: QuranMetadata): List<JumpTarget>? {
    val unit = parseUnitRequest(input) ?: return null
    val starts = unit.kind.starts(metadata)
    val start = starts.getOrNull(unit.number - 1) ?: return emptyList()
    return listOf(JumpTarget(metadata.surah(start.surah), start.ayah, unit))
}
