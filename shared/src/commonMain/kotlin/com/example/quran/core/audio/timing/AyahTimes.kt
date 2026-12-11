package com.example.quran.core.audio.timing

/**
 * Where each ayah starts inside the recording of one surah, in milliseconds. The ayah that sounds at a moment is the
 * last one that has started by then. Before the first ayah (the words a recitation begins with) it is ayah 1, as with
 * the Bismillah of the per-ayah files, see [PlaybackController].
 */
data class AyahTimes(
    val startsMillis: List<Long>,
    val endsMillis: List<Long>,
    /** When each word sounds, where the source times words (QUD); null for every other source. An ayah without word times inside is only marked as an ayah. */
    val words: SurahWords? = null,
) {
    init {
        require(startsMillis.isNotEmpty()) { "A surah has at least one ayah" }
        require(endsMillis.size == startsMillis.size) { "The timing contract needs one end per start: ${startsMillis.size} starts, ${endsMillis.size} ends" }
        startsMillis.forEachIndexed { index, start ->
            val end = endsMillis[index]
            require(start >= 0 && end > start) { "Ayah ${index + 1} has invalid timing $start..$end ms" }
            require(index == 0 || start >= endsMillis[index - 1]) { "Ayah ${index + 1} starts at $start ms before the previous end ${endsMillis[index - 1]} ms" }
        }
    }

    val ayahCount: Int get() = startsMillis.size

    /** Where to start to hear [ayah]. Ayah 1 starts at the beginning of the file, so the words before it are heard. */
    fun startOf(ayah: Int): Long {
        require(ayah in 1..ayahCount) { "Ayah $ayah is outside 1..$ayahCount" }
        return if (ayah == 1) 0L else startsMillis[ayah - 1]
    }

    /** The source's end, never an estimate from the next start. Used only for an explicitly bounded selection or repeat. */
    fun endOf(ayah: Int): Long {
        require(ayah in 1..ayahCount) { "Ayah $ayah is outside 1..$ayahCount" }
        return endsMillis[ayah - 1]
    }

    /** The ayah that sounds at [positionMillis], by binary search. */
    fun ayahAt(positionMillis: Long): Int {
        var low = 0
        var high = startsMillis.size - 1
        var found = 0
        while (low <= high) {
            val middle = (low + high) / 2
            if (startsMillis[middle] <= positionMillis) {
                found = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return found + 1
    }
}
