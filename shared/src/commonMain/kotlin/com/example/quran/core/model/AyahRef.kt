package com.example.quran.core.model

import kotlinx.serialization.Serializable

/** The number of surahs. Fixed by the Quran itself, so a number outside 1..114 is always a bug. */
const val SURAH_COUNT = 114

/**
 * A place in the Quran: surah number (1..114) and ayah number (1 or more).
 * Whether the ayah exists in that surah is checked where the surah's size is known, see [QuranMetadata].
 */
@Serializable
data class AyahRef(val surah: Int, val ayah: Int) : Comparable<AyahRef> {
    init {
        require(surah in 1..SURAH_COUNT) { "Surah $surah is outside 1..$SURAH_COUNT" }
        require(ayah >= 1) { "Ayah $ayah must be 1 or more" }
    }

    /** In reading order: by surah, then by ayah. */
    override fun compareTo(other: AyahRef): Int = if (surah != other.surah) surah.compareTo(other.surah) else ayah.compareTo(other.ayah)

    /** The reference as readers write it, for example 2:255. */
    override fun toString(): String = "$surah:$ayah"
}
