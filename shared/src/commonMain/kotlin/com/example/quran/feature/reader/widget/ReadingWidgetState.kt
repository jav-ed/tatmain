package com.example.quran.feature.reader.widget

import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata

/**
 * What the Continue reading widget says (Project_Manag/Docs/Widgets/reading_Widget.md), for Android and later iOS: the surah, ayah and page where the reader stopped,
 * with the same words as the main menu's card. Before the first reading it offers the opening of the Quran, as the card does. The surah's names come from the
 * Quran's metadata as imported. A tap opens the reader at [place].
 */
class ReadingWidgetState(
    /** "Continue reading", or "Start reading" before the first reading. */
    val label: String,
    val arabicName: String,
    val name: String,
    /** "Ayah 34 of 286", or null before the first reading. */
    val ayah: String?,
    /** "Page 6". */
    val page: String,
    /** How far through the surah, from 0 to 1. */
    val progress: Float,
    val place: AyahRef,
    /** One sentence for a screen reader. */
    val spoken: String,
)

fun readingWidgetState(metadata: QuranMetadata, position: AyahRef?): ReadingWidgetState {
    val place = position ?: AyahRef(1, 1)
    check(metadata.contains(place)) { "The saved position $place does not exist" }
    val surah = metadata.surah(place.surah)
    val label = if (position == null) SharedPagesText.startReading else SharedPagesText.continueReading
    val ayah = position?.let { SharedPagesText.ayahOf(it.ayah, surah.ayahCount) }
    val page = SharedPagesText.page(metadata.pageOf(place))
    return ReadingWidgetState(
        label = label,
        arabicName = surah.arabicName,
        name = surah.transliteratedName,
        ayah = ayah,
        page = page,
        progress = if (position == null) 0f else place.ayah.toFloat() / surah.ayahCount,
        place = place,
        spoken = listOfNotNull(label, surah.transliteratedName, ayah, page).joinToString(", "),
    )
}
