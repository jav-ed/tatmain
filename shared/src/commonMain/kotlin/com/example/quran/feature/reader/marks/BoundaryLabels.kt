package com.example.quran.feature.reader.marks

import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.Sajdah
import com.example.quran.core.model.words.hizbQuarterLabel
import com.example.quran.core.settings.ReaderMark

/**
 * The words of the strip that stands before an ayah where something begins (feature R10), by ayah number, for the
 * marks the reader chose. Where several things begin at the same ayah they are one strip, in the order page, juz, hizb,
 * manzil, ruku. The labels are our own words and numbers made from the structure data, never from the text files.
 */
fun boundaryLabels(metadata: QuranMetadata, surah: Int, marks: Set<ReaderMark>): Map<Int, String> {
    val found = mutableMapOf<Int, MutableList<String>>()
    fun add(start: AyahRef, label: String) {
        if (start.surah == surah) found.getOrPut(start.ayah) { mutableListOf() } += label
    }
    if (ReaderMark.Page in marks) metadata.pageStarts.forEachIndexed { index, start -> add(start, SharedPagesText.page(index + 1)) }
    if (ReaderMark.Juz in marks) metadata.juzStarts.forEachIndexed { index, start -> add(start, SharedPlacesText.juzNumber(index + 1)) }
    if (ReaderMark.Hizb in marks) metadata.hizbQuarterStarts.forEachIndexed { index, start -> add(start, hizbQuarterLabel(index)) }
    if (ReaderMark.Manzil in marks) metadata.manzilStarts.forEachIndexed { index, start -> add(start, SharedPlacesText.manzilNumber(index + 1)) }
    if (ReaderMark.Ruku in marks) {
        // A ruku is counted inside its surah, as the Mushaf counts it.
        val inSurah = metadata.rukuStarts.filter { it.surah == surah }
        inSurah.forEachIndexed { index, start -> add(start, SharedPlacesText.rukuOf(index + 1, inSurah.size)) }
    }
    return found.mapValues { it.value.joinToString(" · ") }
}

/** The places in a surah where a prostration is made, by ayah number. */
fun sajdahsOf(metadata: QuranMetadata, surah: Int): Map<Int, Sajdah> =
    metadata.sajdahs.filter { it.start.surah == surah }.associateBy { it.start.ayah }
