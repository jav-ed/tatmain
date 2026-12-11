package com.example.quran.core.model

/** A place where a sajdah (prostration) is marked, and whether the source calls it recommended or obligatory. */
data class Sajdah(val start: AyahRef, val obligatory: Boolean)

/**
 * The structure around the Quran text: surahs and the places where juz, hizb quarters, manzils, rukus and
 * pages begin. Comes from one metadata file and is checked against the text when the app starts.
 */
class QuranMetadata(
    val surahs: List<SurahInfo>,
    val juzStarts: List<AyahRef>,
    val hizbQuarterStarts: List<AyahRef>,
    val manzilStarts: List<AyahRef>,
    val rukuStarts: List<AyahRef>,
    val pageStarts: List<AyahRef>,
    val sajdahs: List<Sajdah>,
) {
    init {
        require(surahs.size == SURAH_COUNT) { "Metadata has ${surahs.size} surahs, expected $SURAH_COUNT" }
        surahs.forEachIndexed { index, surah ->
            require(surah.number == index + 1) { "Surah at position ${index + 1} is numbered ${surah.number}" }
        }
    }

    /** The surah with this number (1..114). */
    fun surah(number: Int): SurahInfo {
        require(number in 1..SURAH_COUNT) { "Surah $number is outside 1..$SURAH_COUNT" }
        return surahs[number - 1]
    }

    /** The first surah after number [after] that was revealed at [place], or null when none follows. */
    fun nextRevealedAt(place: RevelationPlace, after: Int): SurahInfo? = surahs.drop(after).firstOrNull { it.revelationPlace == place }

    /** The juz (1..30) that holds [ref]: the last juz that begins at or before it. */
    fun juzOf(ref: AyahRef): Int = placeOf(juzStarts, ref, "juz")

    /** The page (1..604) of the Madinah Mushaf that holds [ref]: the last page that begins at or before it. */
    fun pageOf(ref: AyahRef): Int = placeOf(pageStarts, ref, "page")

    private fun placeOf(starts: List<AyahRef>, ref: AyahRef, what: String): Int {
        val index = starts.indexOfLast { it <= ref }
        require(index >= 0) { "No $what begins at or before $ref" }
        return index + 1
    }

    /** The last ayah of the Quran. */
    val lastAyah: AyahRef get() = AyahRef(SURAH_COUNT, surah(SURAH_COUNT).ayahCount)

    /** The ayah that comes right before [ref], the last of the surah before when [ref] opens a surah, or null at the very start. */
    fun ayahBefore(ref: AyahRef): AyahRef? = when {
        ref.ayah > 1 -> AyahRef(ref.surah, ref.ayah - 1)
        ref.surah > 1 -> AyahRef(ref.surah - 1, surah(ref.surah - 1).ayahCount)
        else -> null
    }

    /** True when the surah exists and has this ayah. */
    fun contains(ref: AyahRef): Boolean = ref.ayah <= surah(ref.surah).ayahCount
}
