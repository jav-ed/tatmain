package com.example.quran.core.design.components.rows

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/**
 * One choice that is on or off: its [title] with the switch at its end, and a quieter [description] across the page under them where the choice needs a word of explanation (the words have the
 * whole width, not the part the switch leaves, so a long note is four lines and not six). The whole row is the target of the tap and a screen reader hears it as a switch. The row itself has no margin.
 */
@Composable
fun SwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, description: String? = null) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = Spacing.controlHeight)
            .padding(vertical = Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterVertically),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
            QuranText(title, QuranTheme.typography.body.copy(textDirection = TextDirection.ContentOrLtr), modifier = Modifier.weight(1f))
            SwitchTrack(checked)
        }
        // Labels follow their written language even when the page's controls run right to left.
        if (description != null) NoWidowText(description, QuranTheme.typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = QuranTheme.colors.textSecondary)
    }
}

/** A separate action can change the selection without toggling it. Keep the two touch targets apart. */
@Composable
internal fun SwitchActionRow(
    title: String, description: String?, checked: Boolean, onCheckedChange: (Boolean) -> Unit,
    action: (@Composable () -> Unit)?,
) {
    val type = QuranTheme.typography
    val stacked = isLargeText()
    Column {
        Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = Spacing.controlHeight).padding(vertical = Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                QuranText(title, type.body)
                if (description != null) QuranText(description, type.caption, color = QuranTheme.colors.textSecondary)
            }
            if (!stacked && action != null) Box(Modifier.weight(1.4f), contentAlignment = Alignment.CenterEnd) { action() }
            SwitchTrack(checked)
        }
        if (stacked) action?.invoke()
    }
}

// The switch: off it is an outline with a small quiet knob at the start, on it is the accent with a larger knob at the end, so an answer of no is quieter than an answer of yes and a page of
// switches does not shout where they are off. The knob grows and slides at the pace of the app (at once when less motion is asked for).
@Composable
internal fun SwitchTrack(checked: Boolean) {
    val colors = QuranTheme.colors
    val position by animateFloatAsState(if (checked) 1f else 0f, motionSpec())
    // The fills start from the accent without opacity, so they do not pass through a grey on their way in.
    val colorSpec = motionSpec<Color>(Motion.STANDARD_MILLIS)
    val fill by animateColorAsState(if (checked) colors.accent else colors.accent.copy(alpha = 0f), colorSpec)
    val outline by animateColorAsState(if (checked) colors.accent else colors.edge, colorSpec)
    val knobColor by animateColorAsState(if (checked) colors.onAccent else colors.textSecondary.copy(alpha = OFF_KNOB), colorSpec)
    val knob: Dp = lerp(KNOB_OFF, KNOB_ON, position)
    Box(Modifier.size(width = TRACK_WIDTH, height = TRACK_HEIGHT).clip(CircleShape).background(fill).border(OUTLINE_WIDTH, outline, CircleShape)) {
        Box(
            Modifier
                .offset(x = lerp(INSET_OFF, TRACK_WIDTH - KNOB_ON - INSET_ON, position))
                .align(Alignment.CenterStart)
                .size(knob)
                .clip(CircleShape)
                .background(knobColor),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) LucideIcon(LucideIcons.Check, colors.accent, size = 14.dp)
        }
    }
}

private val TRACK_WIDTH = 52.dp
private val TRACK_HEIGHT = 30.dp
private val KNOB_OFF = 14.dp
private val KNOB_ON = 22.dp
private val INSET_OFF = 8.dp
private val INSET_ON = 4.dp
private val OUTLINE_WIDTH = 1.5.dp
private const val OFF_KNOB = 0.75f
