package com.example.quran.core.design.components.rows.places

import androidx.compose.runtime.Composable
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.model.SurahInfo

/**
 * One place the reader gathered, an ayah or a run of ayat, as a [SurahRow] (without the Arabic name, its end is [trailing]) that names the surah and which ayat ("Ayah 34 of 286", "Ayat 5 to 9
 * of 286"), with [trailing] at its end for what the page lets the reader do with it (take it out of the list). Only a reference and names, never
 * the text of an ayah.
 */
@Composable
fun PassageRow(surah: SurahInfo, passage: SavedPassage, onClick: () -> Unit, trailing: @Composable () -> Unit) {
    val which = if (passage.isSingleAyah) "ayah ${passage.first.ayah}" else "ayat ${passage.first.ayah} to ${passage.last.ayah}"
    SurahRow(
        surah = surah,
        onClick = onClick,
        detail = "${which.replaceFirstChar { it.uppercase() }} of ${surah.ayahCount}",
        note = null,
        showArabicName = false,
        trailing = trailing,
    )
}

/** The same words as in [PassageRow], for a screen reader's name of a button that acts on the place: "Al-Baqara ayah 34". */
fun placeWords(surah: SurahInfo, passage: SavedPassage): String =
    if (passage.isSingleAyah) "${surah.transliteratedName} ayah ${passage.first.ayah}" else "${surah.transliteratedName} ayat ${passage.first.ayah} to ${passage.last.ayah}"
