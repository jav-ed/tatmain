package com.example.quran.core.settings

import com.example.quran.core.model.AyahRef

/** How many places the history keeps. Older ones fall off the end. */
const val RECENT_PLACES_LIMIT = 10

/**
 * The history of where the reader has been (feature P7), newest first. A surah is in it once, at the place the reader last reached in it:
 * reading on in a surah moves that place, it does not add another, so ten places are ten different surahs.
 */
fun List<AyahRef>.withPlace(place: AyahRef): List<AyahRef> = (listOf(place) + filterNot { it.surah == place.surah }).take(RECENT_PLACES_LIMIT)

/** Reads a place written as `surah:ayah` (what [AyahRef.toString] writes). A word in another shape is broken data and stops the load. */
fun parsePlace(word: String): AyahRef {
    val parts = word.split(":")
    check(parts.size == 2) { "A recent place is not written as surah:ayah" }
    return AyahRef(requireNotNull(parts[0].toIntOrNull()) { "A recent place has no surah number" }, requireNotNull(parts[1].toIntOrNull()) { "A recent place has no ayah number" })
}
