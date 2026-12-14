package com.example.quran.feature.dua.categories

import com.example.quran.core.design.components.cards.PageCard
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.riseIn
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.dua.DuaLine
import com.example.quran.feature.dua.DuaWords

/**
 * Today's dua on the card of the page, the one card on it: the eyebrow, the title, the [line] that says where it comes from and the arrow that says "open". It shows the title and the place and
 * never a text of the Quran; the dua itself opens on a tap. Which dua is today's is decided by `DuaLookup.today`.
 */
@Composable
internal fun TodaysDuaCard(title: String, line: String, arriving: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    PageCard(
        modifier
            .riseIn(FirstPageDelays.CARD, arriving)
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {},
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = Spacing.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                QuranText(DuaWords.TODAYS, typography.label, color = colors.ornamentText)
                NoWidowText(title, typography.entry)
                DuaLine(line, typography.caption, color = colors.textSecondary)
            }
            LucideIcon(LucideIcons.ArrowRight, colors.text, size = IconSize.large)
        }
    }
}
