package com.example.quran.core.design.components.rows

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.rows.parts.RowLabels
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/** The same portrait and name in the picker and credits. A sample button keeps its own click. */
@Composable
fun PortraitRow(
    name: String,
    onOpen: () -> Unit,
    portrait: @Composable (Dp) -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {
        LucideIcon(LucideIcons.ChevronRight, QuranTheme.colors.ornament, size = IconSize.large)
    },
    detail: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        portrait(48.dp)
        RowLabels(Modifier.weight(1f)) {
            NameText(name, QuranTheme.typography.body.copy(fontWeight = FontWeight.SemiBold))
            detail()
        }
        trailing()
    }
}
