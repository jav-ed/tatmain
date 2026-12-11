package com.example.quran.feature.downloads.hub

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/** What ends a row of the center. A size with a chevron opens the list of the kind; a word that acts ends the row on the margin and has no chevron. */
internal sealed interface KindEnd {
    class Size(val text: String) : KindEnd
    class Word(val word: String, val quiet: Boolean = false) : KindEnd

    /** Nothing to open or do yet. */
    data object None : KindEnd
}

/**
 * One look for every kind of download and for the temporary cache: an icon, the name, a line that says the state in words and the end of the row.
 * [onClick] is null for a row that only states something (a quiet word and nothing to open).
 */
@Composable
internal fun KindRow(icon: ImageVector, name: String, line: String, end: KindEnd, onClick: (() -> Unit)?, modifier: Modifier = Modifier, onClickLabel: String? = null) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    // At an enlarged text size the end would leave the name a few letters of room, so it goes under the line instead (a word is never cut in two).
    val stacked = LocalDensity.current.fontScale >= STACK_FROM_FONT_SCALE
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick) else Modifier)
            .padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        LucideIcon(icon, colors.accent, size = 22.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            QuranText(name, typography.body.copy(fontWeight = FontWeight.SemiBold))
            NoWidowText(line, typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary)
            if (stacked) KindEndView(end, chevron = false)
        }
        if (!stacked) KindEndView(end, chevron = true) else if (end is KindEnd.Size) LucideIcon(LucideIcons.ChevronRight, colors.ornament, size = 24.dp)
    }
}

@Composable
private fun KindEndView(end: KindEnd, chevron: Boolean) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    when (end) {
        // The figure token is the main menu's 23 sp; in a row beside a 16 sp name it would outweigh the name, so this one is set smaller.
        is KindEnd.Size -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            QuranText(end.text, typography.figure.copy(fontSize = 19.sp, lineHeight = 22.sp, textDirection = TextDirection.ContentOrLtr))
            if (chevron) LucideIcon(LucideIcons.ChevronRight, colors.ornament, size = 24.dp)
        }
        // The word ends on the margin; the target stays 44 dp high like the word of a pack row.
        is KindEnd.Word -> Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.CenterStart) {
            QuranText(end.word, typography.label, color = if (end.quiet) colors.textSecondary else colors.accent)
        }
        KindEnd.None -> Unit
    }
}

/** From this text scale on, the end of a row goes under its line. */
private const val STACK_FROM_FONT_SCALE = 1.3f

/** Facts in one line are separated by a dot that stays with the fact after it, so a wrapped line never ends in a lone dot. */
internal const val FACT_SEPARATOR = " ·\u00A0"

/** The small gold heading of a group of the center, with room above it so the groups read as separate. */
@Composable
internal fun SectionLabel(text: String) {
    QuranText(text, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText, modifier = Modifier.padding(top = Spacing.m))
}
