package com.example.quran.feature.home.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.home.HomeContent
import com.example.quran.feature.home.HomeControl
import com.example.quran.feature.home.HomeWords

/**
 * What one direction brings: the contents this build [offers] as a list, the chosen one ticked. A content that another direction already brings says so, and choosing it swaps the two, so no
 * view is ever on two slides. "Nothing" can be on any number of directions. The choice takes effect at once.
 */
@Composable
fun HomeSlideScreen(direction: FingerDirection, control: HomeControl, offered: List<HomeContent>, onBack: () -> Unit) {
    val settings = control.settings
    PageScaffold(title = direction.label, onBack = onBack) {
        QuranText("What comes when a finger slides ${HomeWords.wayOf(direction)} on the home.", QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
        Column {
            offered.forEachIndexed { index, content ->
                if (index > 0) HairlineDivider()
                val elsewhere = if (content == HomeContent.Nothing) null else settings.directionOf(content)?.takeIf { it != direction }
                ContentRow(
                    content,
                    note = elsewhere?.let { "Now on ${it.label.lowercase()}. The two swap places" } ?: HomeWords.describe(content),
                    selected = settings.contentOf(direction) == content,
                    onClick = { control.change { it.assign(direction, content) } },
                )
            }
        }
    }
}

@Composable
private fun ContentRow(content: HomeContent, note: String, selected: Boolean, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.RadioButton, onClick = onClick).semantics(mergeDescendants = true) { this.selected = selected }.padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            QuranText(content.label, typography.body.copy(fontWeight = FontWeight.SemiBold))
            QuranText(note, typography.caption, color = colors.textSecondary)
        }
        // The tick takes its place even when it is not shown, so the lines do not move when the choice changes.
        if (selected) LucideIcon(LucideIcons.Check, colors.accent, size = 22.dp) else Column(Modifier.size(22.dp)) {}
    }
}
