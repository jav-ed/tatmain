package com.example.quran.core.design.components.rows

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons

/**
 * One entry of a menu: an optional icon in front, a title, a line that says what is behind it, a chevron on the end side and, before the chevron, an optional [preview]:
 * a small picture of what is chosen (the colors of a theme, a sample of a text size), so the row shows its choice and does not only name it. The line under the title never leaves a word alone on its last line.
 * [titleStyle] is for a row whose title is a name the reader chose (a collection), set in the serif of the app instead of the semibold interface face.
 */
@Composable
fun MenuRow(title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, preview: (@Composable () -> Unit)? = null, titleStyle: TextStyle? = null, mark: (@Composable () -> Unit)? = null) {
    require(icon == null || mark == null) { "A menu row has an icon or a mark, not both: '$title'" }
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        if (icon != null) LucideIcon(icon, colors.accent, size = 22.dp) else mark?.invoke()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            QuranText(title, titleStyle ?: typography.body.copy(fontWeight = FontWeight.SemiBold))
            NoWidowText(subtitle, typography.caption, color = colors.textSecondary)
        }
        preview?.invoke()
        LucideIcon(LucideIcons.ChevronRight, colors.ornament, size = 24.dp)
    }
}
