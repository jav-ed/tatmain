package com.example.quran.core.model

/**
 * Made-up structure data for tests that must hold no Quran text and no real boundaries: 114 surahs of [ayahCount] ayat
 * with plain names, and the places where things begin exactly as the test gives them.
 */
fun testMetadata(
    ayahCount: Int = 20,
    juzStarts: List<AyahRef> = emptyList(),
    hizbQuarterStarts: List<AyahRef> = emptyList(),
    manzilStarts: List<AyahRef> = emptyList(),
    rukuStarts: List<AyahRef> = emptyList(),
    pageStarts: List<AyahRef> = emptyList(),
    sajdahs: List<Sajdah> = emptyList(),
) = QuranMetadata(
    surahs = (1..SURAH_COUNT).map {
        SurahInfo(
            number = it, ayahCount = ayahCount, arabicName = "", transliteratedName = "Surah $it", englishName = "Name $it",
            revelationPlace = RevelationPlace.Meccan, revelationOrder = it, rukuCount = 1,
        )
    },
    juzStarts = juzStarts,
    hizbQuarterStarts = hizbQuarterStarts,
    manzilStarts = manzilStarts,
    rukuStarts = rukuStarts,
    pageStarts = pageStarts,
    sajdahs = sajdahs,
)
