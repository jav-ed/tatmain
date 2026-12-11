package com.example.quran.feature.dua.page

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.cards.paper
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.dua.DuaLine
import com.example.quran.feature.dua.DuaWords

/** What the card at the foot of the page leads to: its small line above ("Next dua"), the name that follows, the line that says what it is (none for a topic) and the arrow of the round button. */
internal class FootCard(val label: String, val title: String, val line: String?, val arrow: ImageVector)

/**
 * The end of the page of a dua, in the order of its topic: the way to the dua before it (a quiet row, there is none at the first dua), where this one stands among its topic's duas ("2 of 11"), and a
 * card that names where the reader goes on: the next dua, or the topic itself at the last dua. The row and the card change the dua on this page ([onPrevious], [onCard]) or leave for the topic.
 */
@Composable
internal fun DuaFoot(hasPrevious: Boolean, position: String, card: FootCard, onPrevious: () -> Unit, onCard: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (hasPrevious) PreviousDua(onPrevious)
            Spacer(Modifier.weight(1f))
            QuranText(position, QuranTheme.typography.caption, color = colors.textSecondary)
        }
        FootCardView(card, onCard)
    }
}

// The way back is quiet: a gold chevron and words in the accent colour, no surface, as the second action beside a button is everywhere in the app.
@Composable
private fun PreviousDua(onClick: () -> Unit) {
    val colors = QuranTheme.colors
    Row(
        Modifier.heightIn(min = TARGET_HEIGHT).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick).padding(end = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        LucideIcon(LucideIcons.ChevronLeft, colors.ornament, size = 24.dp)
        QuranText(DuaWords.PREVIOUS_DUA, QuranTheme.typography.label, color = colors.accent)
    }
}

@Composable
private fun FootCardView(card: FootCard, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Row(
        Modifier.fillMaxWidth().paper(CARD_SHAPE).clickable(role = Role.Button, onClick = onClick).semantics(mergeDescendants = true) {}.padding(Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(card.label, typography.label, color = colors.ornamentText)
            NoWidowText(card.title, typography.entry)
            card.line?.let { DuaLine(it, typography.caption) }
        }
        // The round button that says "go": the accent colour, as the main action of a page is.
        Box(Modifier.size(ARROW).clip(CircleShape).background(colors.accent), contentAlignment = Alignment.Center) {
            LucideIcon(card.arrow, colors.onAccent, size = 24.dp)
        }
    }
}

private val ARROW = 48.dp

// The smallest height of a thing to touch.
private val TARGET_HEIGHT = 48.dp
