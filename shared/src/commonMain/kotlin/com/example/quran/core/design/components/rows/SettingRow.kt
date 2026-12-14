package com.example.quran.core.design.components.rows

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.rows.parts.RowChevron
import com.example.quran.core.design.components.rows.parts.RowLabels
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme

/**
 * One line of a settings page, as a line of a table of contents: the name of the choice and, at the end of the line, what is chosen now ([value]), with an optional small picture of it before the
 * words ([preview]: the disc of a theme, a letter of the text size) and a fine chevron. A row that opens something that is not a choice says what is behind it under the name instead ([note]).
 * At the larger text sizes ([isLargeText]) the value moves under the name, so neither is squeezed into a narrow column.
 */
@Composable
fun SettingRow(title: String, onClick: () -> Unit, modifier: Modifier = Modifier, value: String? = null, note: String? = null, preview: (@Composable () -> Unit)? = null) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val stacked = isLargeText()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = ROW_HEIGHT)
            .padding(vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        RowLabels(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                QuranText(title, typography.body)
                if (!stacked && (value != null || preview != null)) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                        preview?.invoke()
                        // A long value (a reciter's name) takes two lines before it is cut.
                        value?.let { QuranText(it, typography.caption.copy(textAlign = TextAlign.End), color = colors.textSecondary, modifier = Modifier.weight(1f, fill = false), maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
            if (stacked && (value != null || preview != null)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                    preview?.invoke()
                    value?.let { QuranText(it, typography.caption, color = colors.textSecondary) }
                }
            }
            note?.let { NoWidowText(it, typography.caption, color = colors.textSecondary) }
        }
        RowChevron()
    }
}

private val ROW_HEIGHT = 52.dp
