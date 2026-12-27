package com.example.quran.core.design.components.rows.places

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.SurahInfo

/**
 * One surah in the list: its number, its name with the Arabic name on the same line and, under them, what it means, how many ayat it has and where it was revealed (Makkah or Madinah), the third quiet
 * item (2026-12-11). The line has the whole width under the two names, so the three fit on a phone at the normal text size.
 * In a quick jump result the detail says the place it opens instead.
 */
@Composable
fun SurahRow(
    surah: SurahInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String = surah.englishName + " · " + SharedPlacesText.ayatCount(surah.ayahCount) + " · " + surah.revelationPlace.placeName,
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
    /** False where the end of the row is taken by something else (the star of a saved place). */
    showArabicName: Boolean = true,
    /** Starts the recitation of this surah from a bare play glyph at the end of the row, or null where the row has none. */
    onListen: (() -> Unit)? = null,
    audio: RowAudio = RowAudio.None,
    numberModifier: Modifier = Modifier,
    /** What stands at the end of a row that has no Arabic name and no play glyph (the star of a saved place), see [PlaceRow]. */
    trailing: (@Composable () -> Unit)? = null,
) {
    PlaceRow(
        badge = surah.number.toString(),
        title = surah.transliteratedName,
        detail = detail,
        arabicName = if (showArabicName) surah.arabicName else null,
        onClick = onClick,
        modifier = modifier,
        onLongClick = onLongClick,
        longClickLabel = longClickLabel,
        onListen = onListen,
        audio = audio,
        numberModifier = numberModifier,
        trailing = trailing,
    )
}
