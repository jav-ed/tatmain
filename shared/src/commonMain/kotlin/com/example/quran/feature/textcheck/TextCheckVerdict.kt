package com.example.quran.feature.textcheck

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.data.TextCheck
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.cards.DeepCardSurface
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

private val CARD_SHAPE = RoundedCornerShape(20.dp)
private val RING_SIZE = 44.dp
private val RING_LINE = 1.5.dp
private val ALERT_FRAME = 1.5.dp
private val MARK_SIZE = 24.dp

/**
 * The answer of the page, the first thing on it. When every file matches it is the one deep card of the page, with a ring that has a tick in it. When one differs it is a plain card with a heavy
 * frame, a filled ring with a cross and the words to follow: the palette has no colour for something wrong, and the accent is the colour of what is well, so the alarm is told by the cross, the ink and
 * the words and never by colour.
 */
@Composable
internal fun Verdict(checked: TextCheck) {
    if (checked.allMatch) MatchCard(checked) else DifferCard(checked)
}

@Composable
private fun MatchCard(checked: TextCheck) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val quiet = colors.heroQuiet
    DeepCardSurface(Modifier.fillMaxWidth().clip(CARD_SHAPE)) {
        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                SealRing(LucideIcons.Check, color = colors.heroOrnament, filled = false)
                QuranText("All ${checked.files.size} files match.", typography.entry, Modifier.weight(1f).semantics { heading() }, color = colors.onHero)
            }
            NoWidowText("The text in your app is exactly as it was when the app was built.", typography.body, color = quiet)
            QuranText("Arabic text: ${checked.version}", typography.caption, color = quiet)
        }
    }
}

@Composable
private fun DifferCard(checked: TextCheck) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Column(Modifier.fillMaxWidth().border(ALERT_FRAME, colors.text, CARD_SHAPE).padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            SealRing(LucideIcons.X, color = colors.text, filled = true, markColor = colors.background)
            QuranText("${checked.files.count { !it.matches }} of ${checked.files.size} files differ from what the build recorded.", typography.entry, Modifier.weight(1f).semantics { heading() })
        }
        QuranText("Do not rely on this text. Tell the owner.", typography.body.copy(fontWeight = FontWeight.SemiBold))
        QuranText("Arabic text: ${checked.version}", typography.caption, color = colors.textSecondary)
    }
}

/** A ring with a mark in it, outlined for good news and filled for bad, so the two differ in more than their colour. */
@Composable
private fun SealRing(mark: ImageVector, color: Color, filled: Boolean, markColor: Color = color) {
    val ring = if (filled) Modifier.background(color, CircleShape) else Modifier.border(RING_LINE, color, CircleShape)
    Box(Modifier.size(RING_SIZE).then(ring), contentAlignment = Alignment.Center) {
        LucideIcon(mark, markColor, size = MARK_SIZE)
    }
}
