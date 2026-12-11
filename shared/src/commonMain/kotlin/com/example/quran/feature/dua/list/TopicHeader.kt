package com.example.quran.feature.dua.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.emblems.EmblemKind
import com.example.quran.core.design.marks.emblems.EmblemMedallion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.dua.DuaLine
import com.example.quran.feature.dua.DuaWords

/**
 * The head of a topic's page: its emblem in a medallion (it draws itself on while the page is [arriving]), how many duas the topic holds in the serif voice and, under it, how much of the Quran they hold
 * ([size], null for a topic with no passage to count). The two lines are one target for a screen reader, the emblem is decoration.
 */
@Composable
internal fun TopicHeader(emblem: EmblemKind, count: Int, size: String?, arriving: Boolean, modifier: Modifier = Modifier) {
    val typography = QuranTheme.typography
    Row(modifier.fillMaxWidth().padding(bottom = Spacing.m), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
        // Standing alone, the emblem wakes once when it has drawn itself on (block Z-D15).
        EmblemMedallion(emblem, MEDALLION, behind = QuranTheme.colors.background, drawOn = arriving, wakeAfterDrawOn = true)
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            QuranText(DuaWords.count(count), typography.entry)
            if (size != null) DuaLine(size, typography.caption)
        }
    }
}

// Larger than the 48 dp medallion of a tile: here it is the page's own mark.
private val MEDALLION = 56.dp
