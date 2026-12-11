package com.example.quran.feature.reader.list

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SURAH_COUNT

/**
 * The list of the reader as one run of surahs (feature R12): the opened surah and the preceding/following ones loaded near an edge.
 * Each surah is its header and then its ayat, so the header of a surah is the item
 * at [headerIndex] and ayah n of it is the item n after that. It only does the counting between list positions and
 * places, it holds no text.
 */
class ReaderSections(private val metadata: QuranMetadata, val firstSurah: Int, val loaded: Int) {
    init {
        require(loaded >= 1) { "A reader shows at least one surah, got $loaded" }
        require(firstSurah in 1..SURAH_COUNT && firstSurah + loaded - 1 <= SURAH_COUNT) { "Surahs $firstSurah and the $loaded after it do not all exist" }
    }

    val lastSurah: Int get() = firstSurah + loaded - 1

    // The item index of each loaded surah's header, then the end of the last one as the count of items.
    private val headerStarts: IntArray = IntArray(loaded + 1).also { starts ->
        for (position in 0 until loaded) starts[position + 1] = starts[position] + 1 + metadata.surah(firstSurah + position).ayahCount
    }

    val itemCount: Int get() = headerStarts[loaded]

    /** True when a surah follows the last loaded one. */
    val hasMore: Boolean get() = lastSurah < SURAH_COUNT

    /** True when a surah precedes the first loaded one. */
    val hasPrevious: Boolean get() = firstSurah > 1

    /** Prepend one complete surah; existing list keys retain their reference even though their indexes change. */
    fun withPrevious(): ReaderSections = ReaderSections(metadata, firstSurah - 1, loaded + 1)

    /** The same run with one more surah. */
    fun withNext(): ReaderSections = ReaderSections(metadata, firstSurah, loaded + 1)

    /** Extend forwards to hold [surah]; earlier surahs use [withPrevious] so their viewport anchor is retained explicitly. */
    fun reaching(surah: Int): ReaderSections = if (surah <= lastSurah) this else ReaderSections(metadata, firstSurah, surah - firstSurah + 1)

    /** The item index of the header of [surah], or null when it is not in the run. */
    fun headerIndex(surah: Int): Int? = if (surah in firstSurah..lastSurah) headerStarts[surah - firstSurah] else null

    /** The item index of [ref], or null when its surah is not in the run. */
    fun indexOf(ref: AyahRef): Int? = headerIndex(ref.surah)?.plus(ref.ayah)

    /** The item to bring to the top of the list to show [ref] the way the reader opens a place: the first ayah of a surah comes with its header. Null when its surah is not in the run. */
    fun topItemFor(ref: AyahRef): Int? = indexOf(ref)?.let { if (ref.ayah == 1) it - 1 else it }

    /** Resolve the existing LazyColumn key, including during the frame when a prepend has changed indexes but not its measured items. */
    fun refAtKey(key: Any): AyahRef {
        require(key is String) { "Reader item key must be a string, got ${key::class}" }
        val fields = key.split(':')
        require(fields.size == 2) { "Reader item key must be header:surah or surah:ayah, got '$key'" }
        val ref = if (fields[0] == "header") fields[1].toIntOrNull()?.let { AyahRef(it, 1) }
        else fields[0].toIntOrNull()?.let { surah -> fields[1].toIntOrNull()?.let { ayah -> AyahRef(surah, ayah) } }
        require(ref != null && ref.surah in firstSurah..lastSurah && metadata.contains(ref)) { "Reader key '$key' is outside the loaded surahs $firstSurah..$lastSurah or names a missing ayah" }
        return ref
    }

    /** The place an item stands for: an ayah is itself, a header is the first ayah of its surah. */
    fun refAt(index: Int): AyahRef {
        require(index in 0 until itemCount) { "Item $index is outside the $itemCount items of the reader" }
        var position = loaded - 1
        while (headerStarts[position] > index) position--
        return AyahRef(firstSurah + position, maxOf(1, index - headerStarts[position]))
    }
}
