package com.example.quran.entries.home.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.layout.Spacing
import com.example.quran.feature.home.HomeWords
import com.example.quran.core.design.components.overview.OverviewHeader
import com.example.quran.feature.menu.MenuBody
import com.example.quran.feature.menu.MenuSection
import com.example.quran.feature.menu.ReadingPlace

/**
 * Every feature over the home, as a view like the others: the Quran's block and the lines of the page of all features, drawn by the same [MenuBody], so the view and the page never disagree.
 * The button in its head leads to the page, which also has the gear for the settings and the way back to the home.
 */
@Composable
fun AllFeaturesOverview(reading: ReadingPlace, quranLine: String, onOpenQuran: () -> Unit, sections: List<MenuSection>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        OverviewHeader(HomeWords.ALL_FEATURES, null)
        MenuBody(reading, quranLine, onOpenQuran, sections)
    }
}
