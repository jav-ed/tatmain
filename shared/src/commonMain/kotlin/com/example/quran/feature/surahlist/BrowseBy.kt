package com.example.quran.feature.surahlist

import com.example.quran.core.audio.PlaySpan
import com.example.quran.core.audio.spanOf
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.words.hizbQuarterLabel

/**
 * The ways the home screen can list the Quran (feature N3). Every list is the places where something begins, from
 * the metadata: a surah, a juz, a hizb quarter, a page of the Madinah Mushaf, a ruku or a manzil. Opening an entry opens
 * the reader there, and each entry says where it begins and where it ends.
 */
enum class BrowseBy(private val labelWords: () -> String, private val itemNameWords: () -> String) {
    Surah({ SharedPlacesText.surah }, { SharedPlacesText.surah }),
    Juz({ SharedPlacesText.juz }, { SharedPlacesText.juz }),
    Hizb({ SharedPlacesText.hizb }, { SharedPlacesText.hizb }),
    Page({ SharedPlacesText.page }, { SharedPlacesText.page }),
    Ruku({ SharedPlacesText.ruku }, { SharedPlacesText.ruku }),
    Manzil({ SharedPlacesText.manzil }, { SharedPlacesText.manzil });

    val label: String get() = labelWords()
    val itemName: String get() = itemNameWords()

    /** Where each entry begins, in order. Entry n (counted from 1) is the (n - 1)th place. */
    fun starts(metadata: QuranMetadata): List<AyahRef> = when (this) {
        Surah -> metadata.surahs.map { AyahRef(it.number, 1) }
        Juz -> metadata.juzStarts
        Hizb -> metadata.hizbQuarterStarts
        Page -> metadata.pageStarts
        Ruku -> metadata.rukuStarts
        Manzil -> metadata.manzilStarts
    }

    /** The name of the entry at [index] (counted from 0): "Juz 5", and for a hizb quarter "Hizb 9 · ½". */
    fun title(index: Int): String = if (this == Hizb) hizbQuarterLabel(index) else "$itemName ${index + 1}"

    /** The number in the star of the entry at [index]: the hizb for a quarter, otherwise the entry's own number. */
    fun badge(index: Int): String = if (this == Hizb) (index / 4 + 1).toString() else (index + 1).toString()

    /** The last ayah the entry at [index] holds: the one before the next entry begins, or the end of the Quran for the last. */
    fun end(metadata: QuranMetadata, index: Int): AyahRef {
        val next = starts(metadata).getOrNull(index + 1) ?: return metadata.lastAyah
        return checkNotNull(metadata.ayahBefore(next)) { "$label ${index + 2} begins at the very start of the Quran" }
    }

    /** The entry at [index] as a run of ayat the player can play, from where it begins to where it ends, cut into the surahs it touches. */
    fun span(metadata: QuranMetadata, index: Int): PlaySpan = metadata.spanOf(title(index), starts(metadata)[index], end(metadata, index))

    /** One short line for a row: where the entry at [index] begins and where it ends as surah and ayah numbers, "2:142 – 3:92", the way a place is typed in the search. The Arabic name of the surah it begins in stands at the end of the row. */
    fun detail(metadata: QuranMetadata, index: Int): String {
        val start = starts(metadata)[index]
        val end = end(metadata, index)
        return "${start.surah}:${start.ayah} \u2013 ${end.surah}:${end.ayah}"
    }
}
