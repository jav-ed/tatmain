package com.example.quran.core.design.components.rows.places

import androidx.compose.runtime.Composable
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.model.SurahInfo

/**
 * One place the reader gathered, an ayah or a run of ayat, as a [SurahRow] (without the Arabic name, its end is [trailing]) that names the surah and which ayat ("Ayah 34 of 286", "Ayat 5 to 9
 * of 286"), with [trailing] at its end where a page wants a control there. A list that takes places away keeps the row bare and answers a hold ([onLongClick]) and a slide ([com.example.quran.core.design.components.rows.remove.RemovableRow]). Only a reference and names, never
 * the text of an ayah.
 */
@Composable
fun PassageRow(
    surah: SurahInfo,
    passage: SavedPassage,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    SurahRow(
        surah = surah,
        onClick = onClick,
        onLongClick = onLongClick,
        longClickLabel = longClickLabel,
        detail = if (passage.isSingleAyah) SharedPlacesText.ayahOfTotal(passage.first.ayah, surah.ayahCount) else SharedPlacesText.ayatOfTotal(passage.first.ayah, passage.last.ayah, surah.ayahCount),
        showArabicName = false,
        trailing = trailing,
    )
}

/** The same words as in [PassageRow], for a screen reader's name of a button that acts on the place: "Al-Baqara ayah 34". */
fun placeWords(surah: SurahInfo, passage: SavedPassage): String =
    if (passage.isSingleAyah) SharedPlacesText.namedAyah(surah.transliteratedName, passage.first.ayah) else SharedPlacesText.namedAyat(surah.transliteratedName, passage.first.ayah, passage.last.ayah)

/** The place as the sheets of the reader's own things write it, with the dot of the notes: "Al-Baqara · ayah 34". */
fun placeLine(surah: SurahInfo, passage: SavedPassage): String =
    if (passage.isSingleAyah) SharedPlacesText.surahAyah(surah.transliteratedName, passage.first.ayah) else SharedPlacesText.surahAyat(surah.transliteratedName, passage.first.ayah, passage.last.ayah)
