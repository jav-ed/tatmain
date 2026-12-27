package com.example.quran.core.model

import com.example.quran.core.language.words.SharedPlacesText

/** Where a surah was revealed, according to the metadata source (Tanzil). Shown as the source states it. */
/**
 * Where a surah was revealed. The constants are the words of the Tanzil metadata, which is read and never changed; [placeName] is our own word for the city, the one the app shows everywhere
 * (owner, 2026-12-11: Makkah and Madinah, not Meccan and Medinan).
 */
enum class RevelationPlace(private val placeNameWords: () -> String) {
    Meccan({ SharedPlacesText.makkah }),
    Medinan({ SharedPlacesText.madinah });

    val placeName: String get() = placeNameWords()
}

/** What the metadata source says about one surah. The names are the source's own words, shown unchanged. */
data class SurahInfo(
    val number: Int,
    val ayahCount: Int,
    val arabicName: String,
    val transliteratedName: String,
    val englishName: String,
    val revelationPlace: RevelationPlace,
    /** Position of this surah in the order of revelation, 1 is the first revealed. */
    val revelationOrder: Int,
    val rukuCount: Int,
)
