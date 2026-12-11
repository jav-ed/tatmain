package com.example.quran.entries.home.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.PageNames
import com.example.quran.feature.home.HomeWords
import com.example.quran.core.design.components.overview.OverviewHeader
import com.example.quran.feature.menu.ReadingBlock
import com.example.quran.feature.menu.ReadingPlace

/** A place the reader was at lately, as a row: the surah by its name and where in it, and the way back to it. Only names and numbers, never a verse. */
class RecentPlaceLine(val name: String, val line: String, val onOpen: () -> Unit)

/**
 * The Quran over the home: the card that takes the reader back to where they stopped, which is the same block as on the main menu (both are front pages that show it, so it is
 * one piece of code), and under it the places the reader was at lately. Nothing of the text of the Quran is shown here.
 */
@Composable
fun QuranOverview(reading: ReadingPlace, onOpenQuran: () -> Unit, recent: List<RecentPlaceLine>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        OverviewHeader(PageNames.ALL_SURAHS, null)
        ReadingBlock(reading, HomeWords.SURAHS_DOOR_LINE, onOpenQuran, title = HomeWords.SURAHS_DOOR)
        if (recent.isNotEmpty()) {
            QuranText("Recent places", QuranTheme.typography.label, color = QuranTheme.colors.ornamentText, modifier = Modifier.semantics { heading() })
            Column {
                recent.forEachIndexed { index, place ->
                    if (index > 0) HairlineDivider()
                    MenuRow(place.name, place.line, place.onOpen)
                }
            }
        }
    }
}
