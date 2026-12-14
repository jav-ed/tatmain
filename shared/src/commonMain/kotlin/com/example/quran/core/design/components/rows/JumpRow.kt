package com.example.quran.core.design.components.rows

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme

/**
 * A row of one line, what it does on the start side and where it leads on the end side: the jumps to another surah, which act where they stand (no chevron), and the way to a page or a sheet
 * (a [chevron]). It has an [icon], a [mark] or neither (its words then stand on the same line as those of the rows with one), never both. A row with nothing to go to is not [enabled]:
 * it is quiet, takes no tap and keeps its place. [onClickLabel] says what a tap does, for a screen reader ("Open", "Play"). [stacked] puts the destination under the title instead of at the end
 * of the line: a row whose destination is a sentence, and every row at a large text size, so the name keeps the room and does not break ("Reci" over "ter").
 */
@Composable
fun JumpRow(
    title: String,
    destination: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    chevron: Boolean = false,
    mark: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    stacked: Boolean = isLargeText(),
) {
    require(icon == null || mark == null) { "A jump row has an icon or a mark, never both: '$title'" }
    val colors = QuranTheme.colors
    // The words of a row are English and its place starts with a number ("35. Faatir"): they read left to right in any layout.
    val titleStyle = QuranTheme.typography.body.copy(textDirection = TextDirection.ContentOrLtr)
    val placeStyle = QuranTheme.typography.caption.copy(textDirection = TextDirection.ContentOrLtr)
    val titleColor = if (enabled) colors.text else colors.textSecondary
    Row(
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick).padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        when {
            icon != null -> LucideIcon(icon, colors.accent, size = IconSize.action)
            mark != null -> mark()
            else -> Spacer(Modifier.width(IconSize.action))
        }
        if (stacked) {
            Column(Modifier.weight(1f)) {
                QuranText(title, titleStyle, color = titleColor)
                QuranText(destination, placeStyle, color = colors.textSecondary)
            }
        } else {
            QuranText(title, titleStyle, color = titleColor, modifier = Modifier.weight(1f))
            QuranText(destination, placeStyle, color = colors.textSecondary)
        }
        if (chevron) LucideIcon(LucideIcons.ChevronRight, colors.ornament, size = IconSize.regular)
    }
}
