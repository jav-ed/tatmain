package com.example.quran.feature.surahlist.search.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata

/**
 * What the search shows before anything is typed: the places the reader was at before (P7), what was searched lately (N8), and until the first search is remembered an example of
 * every way the search understands. The places come first, as each is a destination of its own and the words are a way to one.
 */
@Composable
internal fun SearchStart(
    places: List<AyahRef>,
    recent: List<String>,
    metadata: QuranMetadata,
    translationReady: Boolean,
    onOpenPlace: (AyahRef) -> Unit,
    onClearPlaces: () -> Unit,
    onChoose: (String) -> Unit,
    onClearRecent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        if (places.isNotEmpty()) RecentPlacesSection(places, metadata, onOpenPlace, onClearPlaces)
        if (recent.isNotEmpty()) RecentSearchesSection(recent, onChoose, onClearRecent) else SearchExamples(translationReady, onChoose)
    }
}
