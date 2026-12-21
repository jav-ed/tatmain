package com.example.quran.core.design.components.controls.buttons

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranIndication
import com.example.quran.core.design.theme.QuranTheme

/** One main action in the palette's foot colors. Several actions in a list use [quiet] hairlines. */
@Composable
fun PrimaryButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    icon: ImageVector? = null, quiet: Boolean = false,
    containerColor: Color = QuranTheme.colors.foot, contentColor: Color = QuranTheme.colors.onFoot,
) {
    val colors = QuranTheme.colors
    val ink = when {
        !enabled -> colors.disabled
        quiet -> colors.text
        else -> contentColor
    }
    val surface = if (quiet) {
        Modifier.drawBehind { drawLine(colors.divider, Offset.Zero, Offset(size.width, 0f), HAIRLINE.toPx()) }
    } else {
        Modifier.clip(ControlStyle.standard).background(if (enabled) containerColor else colors.highlight)
    }
    Row(
        modifier = modifier.then(surface)
            .heightIn(min = Spacing.controlHeight)
            .clickable(interactionSource = null, indication = QuranIndication(ink), enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (quiet) 0.dp else Spacing.l, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        QuranText(label, QuranTheme.typography.entry, color = ink, modifier = Modifier.weight(1f, fill = false).padding(end = Spacing.l))
        LucideIcon(icon ?: LucideIcons.ArrowRight, ink, size = IconSize.regular)
    }
}

/**
 * A quiet button that is only a word on a short rule, for the second action beside a [PrimaryButton], a way to read on, or an answer to a question. The word has room around it for the finger,
 * so a button that stands at the start of a column ([atStart]) is pulled back by that room: its word then sits on the margin of the page like the text above it, and the touch area
 * reaches into the margin.
 */
@Composable
fun TextButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, atStart: Boolean = false) {
    val colors = QuranTheme.colors
    val rule = colors.divider
    Box(
        modifier = modifier
            .then(if (atStart) Modifier.offset(x = -Spacing.m) else Modifier)
            .heightIn(min = Spacing.compactTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        contentAlignment = Alignment.Center,
    ) {
        QuranText(
            label,
            QuranTheme.typography.label,
            color = colors.accent,
            modifier = Modifier.drawBehind {
                val y = size.height + RULE_DROP.toPx()
                drawLine(rule, Offset(0f, y), Offset(size.width, y), HAIRLINE.toPx())
            },
        )
    }
}

private val RULE_DROP = 2.dp
