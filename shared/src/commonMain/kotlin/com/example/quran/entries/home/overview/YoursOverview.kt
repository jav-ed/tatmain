package com.example.quran.entries.home.overview

import com.example.quran.core.language.words.HomeText
import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.overview.OverviewHeader

/** One thing the reader keeps, as a row: what it is, how much of it there is now, and the way into it. */
class YoursLine(val icon: ImageVector, val title: String, val line: String, val onOpen: () -> Unit)

/**
 * What is the reader's own, over the home: the saved ayat, the notes, the collections and the reading goal, each as one quiet row that says how much there is. It is a list and no
 * ring: a ring is a streak and presses the reader, and the home is calm. The rows are given by the place that wires the features together, as the features do not know each other.
 */
@Composable
fun YoursOverview(lines: List<YoursLine>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        OverviewHeader(SharedPagesText.yours, HomeText.yoursLine)
        Column {
            lines.forEachIndexed { index, line ->
                if (index > 0) HairlineDivider()
                MenuRow(line.title, line.line, line.onOpen, icon = line.icon)
            }
        }
    }
}
