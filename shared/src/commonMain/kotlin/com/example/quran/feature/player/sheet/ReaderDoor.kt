package com.example.quran.feature.player.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.cards.DeepCardSurface
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The first door of the Go to page, and the strongest: the reader at the ayah that plays ([line] says which), as the one deep card of the page, with how far through the surah the recitation is
 * along its foot ([progress], in gold). The owner wants this door clearly stronger than the way to All surahs (2026-12-05), which is a quiet row among the other surahs below it; a block that joined
 * the two, and then one card split into two equal halves, both read as two doors of one weight.
 */
@Composable
internal fun ReaderDoor(line: String, progress: Float, onShowInReader: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Column(Modifier.fillMaxWidth().clip(SHAPE)) {
        DeepCardSurface(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onShowInReader).semantics(mergeDescendants = true) {}) {
            Row(
                Modifier.fillMaxWidth().padding(start = Spacing.xl, end = Spacing.l, top = Spacing.xl, bottom = Spacing.xl),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Column(Modifier.weight(1f)) {
                    QuranText("Show in the reader", typography.entry, color = colors.onHero)
                    QuranText(line, typography.caption, color = colors.heroQuiet)
                }
                Box(Modifier.size(48.dp).clip(CircleShape).background(colors.heroOrnament), contentAlignment = Alignment.Center) {
                    LucideIcon(LucideIcons.ArrowRight, colors.heroDeep, size = 24.dp)
                }
            }
        }
        // A playback position can be a hair past the end, and a fraction outside 0 to 1 stops the layout, so it is held inside.
        Box(Modifier.fillMaxWidth().height(SEAM_HEIGHT).background(colors.heroDeep)) {
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(SEAM_HEIGHT).background(colors.heroOrnament))
        }
    }
}

private val SHAPE = RoundedCornerShape(16.dp)
private val SEAM_HEIGHT = 3.dp
