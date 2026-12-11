package com.example.quran.core.design.components.controls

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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The button of the main action on a page, a word in the voice face on a rule of ink, with an arrow (or its own [icon]) at the end (2026-12-11, in place of the filled capsule).
 * It is as wide as the caller makes it: filled it spans the margins and the arrow stands at the far end, unfilled it is the word and its arrow with a rule as long as both.
 * A sheet's one action is not this but the foot of the sheet (`SheetFoot`). Where several choices stand under each other (a sheet that asks what to do), [quiet] draws each on a hairline and not on ink.
 * When it is not [enabled] it is dimmed and a tap does nothing, and a screen reader hears it as unavailable.
 */
@Composable
fun PrimaryButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, quiet: Boolean = false) {
    val colors = QuranTheme.colors
    val ink = if (enabled) colors.text else colors.textSecondary.copy(alpha = DIMMED)
    val rule = if (enabled && !quiet) colors.text else colors.divider
    Row(
        modifier = modifier
            .heightIn(min = ACTION_HEIGHT)
            .drawBehind { drawLine(rule, Offset(0f, 0f), Offset(size.width, 0f), RULE.toPx()) }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        QuranText(label, QuranTheme.typography.entry, color = ink, modifier = Modifier.weight(1f, fill = false).padding(end = Spacing.l))
        LucideIcon(icon ?: LucideIcons.ArrowRight, ink, size = 20.dp)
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
            .heightIn(min = 44.dp)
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
                drawLine(rule, Offset(0f, y), Offset(size.width, y), RULE.toPx())
            },
        )
    }
}

private val ACTION_HEIGHT = 56.dp
private val RULE = 1.dp
private val RULE_DROP = 2.dp
private const val DIMMED = 0.55f
