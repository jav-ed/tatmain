package com.example.quran.feature.surahlist.search.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.controls.selection.ChoiceChip

/**
 * The places and words searched lately, one tap each to search them again, and a way to clear them all (feature N8).
 * They are shown while the field is empty, and stay on the device.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecentSearchesSection(recent: List<String>, onChoose: (String) -> Unit, onClear: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        StartHead("Recent searches", "Clear", onClear, actionDescription = "Clear searches")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            recent.forEach { query -> ChoiceChip(query, selected = false, onClick = { onChoose(query) }) }
        }
    }
}
