package com.example.quran.core.design.components.controls

import com.example.quran.core.design.icons.LucideIcon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.components.text.QuranText

/**
 * The button of the main action on a sheet or page, filled with the accent color. When it is not [enabled] it is dimmed and a tap does
 * nothing, and a screen reader hears it as unavailable.
 */
@Composable
fun PrimaryButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    val colors = QuranTheme.colors
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) colors.accent else colors.accent.copy(alpha = DIMMED_OPACITY))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            if (icon != null) LucideIcon(icon, colors.onAccent, size = 16.dp)
            QuranText(label, QuranTheme.typography.label, color = colors.onAccent)
        }
    }
}

/**
 * A quiet button that is only words in the accent color, for the second action beside a [PrimaryButton] or an answer to a question. The words have room around them for the finger,
 * so a button that stands at the start of a column ([atStart]) is pulled back by that room: its words then sit on the margin of the page like the text above it, and the touch area
 * reaches into the margin.
 */
@Composable
fun TextButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, atStart: Boolean = false) {
    Box(
        modifier = modifier
            .then(if (atStart) Modifier.offset(x = -Spacing.m) else Modifier)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        contentAlignment = Alignment.Center,
    ) {
        QuranText(label, QuranTheme.typography.label, color = QuranTheme.colors.accent)
    }
}

private const val DIMMED_OPACITY = 0.35f
