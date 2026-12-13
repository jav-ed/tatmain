package com.example.quran.feature.surahlist.search.match

import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SurahInfo

/** A place the quick jump can open: a surah and an ayah inside it. [unit] is set when the place is where a page or a juz begins. */
data class JumpTarget(val surah: SurahInfo, val ayah: Int, val unit: PlaceUnit? = null, val ayahSpecified: Boolean = false)

/** Everything the quick jump understands: a page or juz by prefix (p50, j5), or else a surah by number or name with an optional ayah. */
fun findPlaces(input: String, metadata: QuranMetadata): List<JumpTarget> = findUnitTarget(input, metadata) ?: findJumpTargets(input, metadata.surahs)

/**
 * Turns what the reader typed into the places it can mean, best match first.
 *
 *   2   34  or  2:34  or  2.34   surah 2, ayah 34
 *   36                           surah 36 (and surahs that start with 36), at ayah 1
 *   baqara 34                    the surah whose name starts with that, ayah 34
 *   kahf  or  al-kahf  or  cow   by transliterated or English name, with or without the article
 *
 * A page or a juz by prefix (p50, j5, page 50, juz 5) is answered by [findPlaces], which calls this for the rest.
 *
 * This is only input matching on the metadata names. It never touches Quran text. An ayah that is
 * past the end of a surah is not offered: the reader sees "nothing found" and corrects the number.
 */
fun findJumpTargets(input: String, surahs: List<SurahInfo>): List<JumpTarget> {
    val tokens = input.split(SEPARATORS).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return emptyList()

    val ayahToken = tokens.last().takeIf { tokens.size > 1 && it.all(Char::isDigit) }
    val ayah = if (ayahToken == null) null else ayahToken.toIntOrNull() ?: return emptyList()
    val head = if (ayahToken == null) tokens else tokens.dropLast(1)

    val matches = if (head.size == 1 && head[0].all(Char::isDigit)) {
        matchNumber(head[0], surahs, exactOnly = ayah != null)
    } else {
        matchName(head.joinToString(""), surahs)
    }
    return matches
        .map { JumpTarget(it, ayah ?: 1, ayahSpecified = ayah != null) }
        .filter { it.ayah in 1..it.surah.ayahCount }
}

// Spaces, colon, dot and comma all separate the parts: people type 2 34, 2:34 and 2.34 alike.
private val SEPARATORS = Regex("[\\s:.,]+")

// A typed number matches the surah with exactly that number first, then surahs whose number starts with it.
private fun matchNumber(digits: String, surahs: List<SurahInfo>, exactOnly: Boolean): List<SurahInfo> {
    val number = digits.toIntOrNull() ?: return emptyList()
    val exact = surahs.filter { it.number == number }
    if (exactOnly) return exact
    return exact + surahs.filter { it.number != number && it.number.toString().startsWith(digits) }
}

private fun matchName(typed: String, surahs: List<SurahInfo>): List<SurahInfo> {
    val query = lettersOnly(typed)
    if (query.isEmpty()) return emptyList()
    val ranked = surahs.mapNotNull { surah ->
        val rank = nameRank(query, surah)
        if (rank == null) null else rank to surah
    }
    return ranked.sortedWith(compareBy({ it.first }, { it.second.number })).map { it.second }
}

// 0 is an exact name, 1 a name that starts with what was typed, 2 a typed word that runs a little past the name
// (baqarah for Baqara). Null means no match.
private fun nameRank(query: String, surah: SurahInfo): Int? {
    val candidates = nameCandidates(surah.transliteratedName) + nameCandidates(surah.englishName)
    if (candidates.any { it == query }) return 0
    if (candidates.any { it.startsWith(query) }) return 1
    if (candidates.any { it.length >= MIN_NAME_FOR_LONGER_QUERY && query.startsWith(it) }) return 2
    return null
}

// A name can be found by its whole spelling or from any of its words on: "Ash-Shu'araa" by ashshuaraa or shuaraa,
// "The Cow" by thecow or cow. Apostrophes are dropped first so a word is not cut in two at them.
private fun nameCandidates(name: String): List<String> {
    val words = name.lowercase().filter { it !in APOSTROPHES }.split(Regex("[^a-z]+")).filter { it.isNotEmpty() }
    return words.indices.map { start -> words.drop(start).joinToString("") }
}

private fun lettersOnly(text: String): String = text.lowercase().filter { it in 'a'..'z' }

private const val APOSTROPHES = "'’ʿʾ`"
private const val MIN_NAME_FOR_LONGER_QUERY = 4
