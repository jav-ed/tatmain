package com.example.quran.feature.surahlist.search.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.selection.ActionChip
import com.example.quran.core.design.components.controls.selection.ActionChips
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.language.words.SurahsListText
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata

/**
 * The places the reader was at before the one to continue from (feature P7), one tap each to go back there, and a way to clear them.
 * The history stays on the device. A place is named by its surah and ayah, as the "Continue reading" row names it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecentPlacesSection(places: List<AyahRef>, metadata: QuranMetadata, onOpen: (AyahRef) -> Unit, onClear: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        StartHead(SurahsListText.recentPlaces, SurahsListText.clear, onClear, actionDescription = SurahsListText.clearPlaces)
        ActionChips {
            places.forEach { place -> ActionChip(SurahsListText.placeAt(metadata.surah(place.surah).transliteratedName, place.ayah), onClick = { onOpen(place) }) }
        }
    }
}
