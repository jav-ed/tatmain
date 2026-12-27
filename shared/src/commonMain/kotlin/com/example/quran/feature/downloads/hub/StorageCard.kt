package com.example.quran.feature.downloads.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.quran.ReadingNameText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.language.words.DownloadsPageText
import com.example.quran.core.language.words.PlayerRecitersText

/**
 * The one strong moment of the downloads center: the room the downloads take, as the large figure of the app's serif, split in one bar with the names under it
 * (color is never the only sign). Before anything is downloaded it is the line of the hub instead of a zero. [free] is null where the phone cannot say.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StorageCard(byKind: Map<AssetKind, Long>, free: Long?, checking: Boolean) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val figures = typography.caption.copy(textDirection = TextDirection.ContentOrLtr)
    val total = byKind.values.sum()
    val room = free?.let { DownloadsPageText.free(formatBytes(it)) }
    // The recitations are read last. A figure shown before they are in would be too low and then change, so the card says what it is doing instead.
    if (checking) {
        // As tall as the finished card (measured on the emulator, 2026-10-29), so the rows below do not drop when the figure arrives.
        Column(modifier = Modifier.heightIn(min = CHECKING_CARD_HEIGHT), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(PlayerRecitersText.onThisPhone, figures, color = colors.textSecondary)
            QuranText(DownloadsPageText.checking, typography.body, color = colors.textSecondary)
        }
        return
    }
    if (total == 0L) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            QuranText(DownloadsPageText.hero, typography.brand)
            QuranText(listOfNotNull(DownloadsPageText.nothingYet, room?.let { DownloadsPageText.roomOnPhone(it) }).joinToString(FACT_SEPARATOR), figures, color = colors.textSecondary)
        }
        return
    }
    val parts = storageSegments(byKind)
    Column(modifier = Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        QuranText(PlayerRecitersText.onThisPhone, figures, color = colors.textSecondary)
        QuranText(formatBytes(total), typography.display.copy(textDirection = TextDirection.ContentOrLtr))
        QuranText(listOfNotNull(DownloadsPageText.usedBy, room).joinToString(FACT_SEPARATOR), figures, color = colors.textSecondary)
        Row(Modifier.padding(top = Spacing.m).fillMaxWidth().height(BAR_HEIGHT).clip(RoundedCornerShape(BAR_HEIGHT / 2)), horizontalArrangement = Arrangement.spacedBy(BAR_GAP)) {
            // A part too small to see still shows as a sliver, so it is not mistaken for nothing.
            parts.forEach { part -> Box(Modifier.weight(maxOf(part.bytes.toFloat(), total * MIN_SHARE)).fillMaxHeight().background(part.tone.color())) }
        }
        FlowRow(Modifier.padding(top = Spacing.s), horizontalArrangement = Arrangement.spacedBy(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            parts.forEach { part ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Box(Modifier.size(DOT).clip(CircleShape).background(part.tone.color()))
                    ReadingNameText(part.name, figures, color = colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun SegmentTone.color(): Color = when (this) {
    SegmentTone.Main -> QuranTheme.colors.accent
    SegmentTone.Second -> QuranTheme.colors.ornament
    SegmentTone.Rest -> QuranTheme.colors.textSecondary
}

private val BAR_HEIGHT = 10.dp
private val BAR_GAP = 3.dp
private val DOT = 9.dp
private val CHECKING_CARD_HEIGHT = 171.dp
private const val MIN_SHARE = 0.02f
