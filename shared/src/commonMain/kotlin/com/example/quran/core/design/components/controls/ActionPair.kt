package com.example.quran.core.design.components.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranIndication
import com.example.quran.core.design.theme.QuranTheme

/** Give both actions half the row. Stack when either label would wrap, including at larger text sizes. */
@Composable
internal fun ActionPair(
    secondary: String, onSecondary: () -> Unit,
    primary: String, onPrimary: () -> Unit, primaryIcon: ImageVector? = null,
) {
    Layout(content = {
        PairButton(secondary, onSecondary, filled = false)
        PairButton(primary, onPrimary, filled = true, icon = primaryIcon)
    }, modifier = Modifier.fillMaxWidth()) { buttons, constraints ->
        val gap = Spacing.m.roundToPx()
        val width = constraints.maxWidth
        val half = (width - gap) / 2
        val stack = buttons.any { it.maxIntrinsicWidth(Constraints.Infinity) > half }
        val cell = Constraints.fixedWidth(if (stack) width else half)
        val first = buttons[0].measure(cell)
        val second = buttons[1].measure(cell)
        val height = if (stack) first.height + gap + second.height else maxOf(first.height, second.height)
        layout(width, height) {
            first.placeRelative(0, 0)
            if (stack) second.placeRelative(0, first.height + gap)
            else second.placeRelative(width - half, 0)
        }
    }
}

@Composable
private fun PairButton(label: String, onClick: () -> Unit, filled: Boolean, icon: ImageVector? = null) {
    val colors = QuranTheme.colors
    val ink = if (filled) colors.onFoot else colors.text
    val shape = ControlStyle.standard
    val surface = if (filled) Modifier.background(colors.foot) else Modifier.border(HAIRLINE, colors.ornament, shape)
    Row(
        Modifier.heightIn(min = Spacing.controlHeight).clip(shape).then(surface)
            .clickable(interactionSource = null, indication = QuranIndication(ink), role = Role.Button, onClick = onClick)
            .padding(Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) LucideIcon(icon, ink, size = IconSize.inline)
        QuranText(label, QuranTheme.typography.body, color = ink, textAlign = TextAlign.Center)
    }
}
