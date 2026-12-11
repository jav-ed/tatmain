package com.example.quran.core.design.components.rows.places

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.model.SurahInfo

/**
 * One surah in the list: its number in a ring, its name and, under it, what it means; at the end its Arabic name and how many ayat it has. Where it was revealed is not here, so
 * that no name wraps and every row has the same height: it is on the card of the surah in the reader and on the facts page, a long press away (changed 2026-10-21).
 * In a quick jump result the detail says the place it opens instead.
 */
@Composable
fun SurahRow(
    surah: SurahInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String = surah.englishName,
    note: String? = "${surah.ayahCount} ayat",
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
    /** False where the end of the row is taken by something else (the star of a saved place). */
    showArabicName: Boolean = true,
    /** Starts the recitation of this surah from a small play button at the end of the row, or null where the row has none. */
    onListen: (() -> Unit)? = null,
    audio: RowAudio = RowAudio.None,
    /** What stands at the end of a row that has no Arabic name and no play button (the star of a saved place), see [PlaceRow]. */
    trailing: (@Composable () -> Unit)? = null,
) {
    PlaceRow(
        badge = surah.number.toString(),
        title = surah.transliteratedName,
        detail = detail,
        arabicName = if (showArabicName) surah.arabicName else null,
        onClick = onClick,
        modifier = modifier,
        note = note,
        onLongClick = onLongClick,
        longClickLabel = longClickLabel,
        onListen = onListen,
        audio = audio,
        trailing = trailing,
    )
}
