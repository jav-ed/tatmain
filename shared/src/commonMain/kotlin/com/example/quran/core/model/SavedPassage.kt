package com.example.quran.core.model


/**
 * One saved place (feature P1): an ayah, or a run of ayat inside one surah. It is written "surah:ayah" for one ayah and
 * "surah:first-last" for a run, so what older versions saved (one ayah each) is read as it is.
 * A run stays inside one surah: a reader who wants to carry on into the next surah saves a second passage.
 */
data class SavedPassage(val first: AyahRef, val last: AyahRef = first) : Comparable<SavedPassage> {
    init {
        require(first.surah == last.surah) { "A saved passage stays inside one surah, not $first to $last" }
        require(first.ayah <= last.ayah) { "A saved passage runs forward, not $first to $last" }
    }

    val surah: Int get() = first.surah

    val ayahCount: Int get() = last.ayah - first.ayah + 1

    val isSingleAyah: Boolean get() = first == last

    operator fun contains(ref: AyahRef): Boolean = ref.surah == surah && ref.ayah in first.ayah..last.ayah

    /** Whether every ayah of [other] is also in this passage. */
    fun covers(other: SavedPassage): Boolean = other.surah == surah && other.first.ayah >= first.ayah && other.last.ayah <= last.ayah

    /** Whether the passages have at least one ayah in common. */
    fun overlaps(other: SavedPassage): Boolean = surah == other.surah && first <= other.last && last >= other.first

    /** In reading order: by place, a shorter run before a longer one that starts at the same ayah. */
    override fun compareTo(other: SavedPassage): Int = if (first != other.first) first.compareTo(other.first) else last.compareTo(other.last)

    override fun toString(): String = if (isSingleAyah) "$first" else "$first-${last.ayah}"

    companion object {
        /** Reads what [toString] wrote. A word that is neither "surah:ayah" nor "surah:first-last" is broken data and stops the load. */
        fun parse(word: String): SavedPassage {
            val parts = word.split(":")
            check(parts.size == 2) { "A saved place is not written as surah:ayah or surah:first-last" }
            val surah = requireNotNull(parts[0].toIntOrNull()) { "A saved place has no surah number" }
            val ayahs = parts[1].split("-")
            check(ayahs.size in 1..2) { "A saved place has more than one dash" }
            val first = requireNotNull(ayahs[0].toIntOrNull()) { "A saved place has no ayah number" }
            val last = if (ayahs.size == 2) requireNotNull(ayahs[1].toIntOrNull()) { "A saved place has no last ayah number" } else first
            return SavedPassage(AyahRef(surah, first), AyahRef(surah, last))
        }
    }
}

/** Build once per saved set. Drawing a row must never walk every saved passage, even when several overlap. */
internal class SavedAyahIndex(passages: Set<SavedPassage>, metadata: QuranMetadata) {
    private val bySurah = arrayOfNulls<BooleanArray>(SURAH_COUNT + 1)

    init {
        for (passage in passages) {
            val surah = passage.surah
            val flags = bySurah[surah] ?: BooleanArray(metadata.surah(surah).ayahCount + 1).also { bySurah[surah] = it }
            check(passage.last.ayah < flags.size) { "Saved passage $passage exceeds the ${flags.size - 1} ayat in surah $surah" }
            flags.fill(true, passage.first.ayah, passage.last.ayah + 1)
        }
    }

    operator fun contains(ref: AyahRef): Boolean = bySurah[ref.surah]?.getOrNull(ref.ayah) == true
}

/** For one-off actions. Rendering a list uses [SavedAyahIndex]. */
fun Set<SavedPassage>.containsAyah(ref: AyahRef): Boolean = any { ref in it }

/** The saved places that hold the ayah, in reading order. Usually one, two when saved places overlap. */
fun Set<SavedPassage>.holding(ref: AyahRef): List<SavedPassage> = filter { ref in it }.sorted()

/** The set with [passage] in it. Saved places that lie completely inside it are taken in, so nothing is saved twice. */
fun Set<SavedPassage>.withSaved(passage: SavedPassage): Set<SavedPassage> = (filterNot { passage.covers(it) } + passage).toSet()

/** The set without any saved place that holds the ayah. */
fun Set<SavedPassage>.withoutAyah(ref: AyahRef): Set<SavedPassage> = filterNot { ref in it }.toSet()
