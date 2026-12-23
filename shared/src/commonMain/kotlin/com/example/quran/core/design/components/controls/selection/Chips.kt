package com.example.quran.core.design.components.controls.selection

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

// A chip set in a font of its own keeps the full line box of its label, so the chips of different faces stand equally tall: by default the top and the bottom
// of a line are trimmed to the height of the face, which makes Literata's chip taller and Newsreader's lower than the rest.
private val SPECIMEN_LINE = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

/** Only mutually exclusive choices belong in a selection group. Shortcuts share its layout. */
@Composable
fun ChoiceChips(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    ChipFlow(modifier.selectableGroup(), content)
}

@Composable
fun ActionChips(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    ChipFlow(modifier, content)
}

@Composable
private fun ChipFlow(modifier: Modifier, content: @Composable () -> Unit) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) { content() }
}

/** A [waiting] choice is the one that would be taken, shown by a firmer edge while nothing is chosen. A choice has persistent selection. An action such as reopening a search has only a click. */
@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, fontFamily: FontFamily? = null, waiting: Boolean = false) {
    Chip(label, selected, modifier, fontFamily, Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick), waiting = waiting)
}

/** Reserve the tick's width so selecting multiple effects cannot move the next target. */
@Composable
fun ToggleChip(label: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Chip(label, checked, modifier, null, Modifier.toggleable(checked, role = Role.Checkbox, onValueChange = onChange), tick = true)
}

@Composable
fun ActionChip(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Chip(label, false, modifier, null, Modifier.clickable(role = Role.Button, onClick = onClick))
}

@Composable
private fun Chip(label: String, selected: Boolean, modifier: Modifier, fontFamily: FontFamily?, interaction: Modifier, tick: Boolean = false, waiting: Boolean = false) {
    val colors = QuranTheme.colors
    val shape = ControlStyle.compact
    // The ring and the name glide to the new choice instead of jumping, which also shows the reader which chip took over. The ring grows from the hairline, so it is the only thing that changes.
    val active = if (tick) colors.ornamentText else colors.accent
    val outline by animateColorAsState(if (selected) active else if (waiting) colors.edge else colors.divider, motionSpec<Color>(Motion.QUICK_MILLIS))
    val ink by animateColorAsState(if (selected) active else colors.text, motionSpec<Color>(Motion.QUICK_MILLIS))
    val ringWidth by animateDpAsState(if (selected && !tick) ControlStyle.emphasisWidth else HAIRLINE, motionSpec<Dp>(Motion.QUICK_MILLIS))
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (tick && selected) colors.highlight else colors.surface)
            .border(ringWidth, outline, shape)
            .then(interaction)
            .sizeIn(minWidth = Spacing.touchTarget, minHeight = Spacing.touchTarget)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        contentAlignment = Alignment.Center,
    ) {
        // Keep a number with its unit in a mirrored row. The first strong character still decides the script direction.
        val style = QuranTheme.typography.label.copy(textDirection = TextDirection.ContentOrLtr)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            if (tick) Box(Modifier.size(14.dp)) {
                LucideIcon(if (selected) LucideIcons.Check else LucideIcons.Plus, ink, size = 14.dp)
            }
            QuranText(label, if (fontFamily == null) style else style.copy(fontFamily = fontFamily, lineHeightStyle = SPECIMEN_LINE), color = ink)
        }
    }
}
