package com.example.quran.core.design.components.controls.selection

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.components.text.QuranText

// A chip set in a font of its own keeps the full line box of its label, so the chips of different faces stand equally tall: by default the top and the bottom
// of a line are trimmed to the height of the face, which makes Literata's chip taller and Newsreader's lower than the rest.
private val SPECIMEN_LINE = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

/**
 * A rounded option that is either chosen or not, for the choices that stay chips: the fonts (a chip is its own specimen) and the quiet links to a recent place or search. The chosen chip stands
 * in a ring of the accent with its name in the accent and nothing filled, because a chosen state in this app is a ring, a tick or an underline and never a hard fill (Design/Navigation/choice_Controls.md).
 * The other choices use the control that fits them: [UnderlineTabs] for a few short names, [com.example.quran.core.design.components.rows.ChoiceRow] for long names with a text under them. A choice of a font is set in that font ([fontFamily]).
 * A screen reader hears which chip is chosen.
 */
@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, fontFamily: FontFamily? = null) {
    val colors = QuranTheme.colors
    val shape = RoundedCornerShape(12.dp)
    // The ring and the name glide to the new choice instead of jumping, which also shows the reader which chip took over. The ring grows from the hairline, so it is the only thing that changes.
    val outline by animateColorAsState(if (selected) colors.accent else colors.divider, motionSpec<Color>(Motion.QUICK_MILLIS))
    val ink by animateColorAsState(if (selected) colors.accent else colors.text, motionSpec<Color>(Motion.QUICK_MILLIS))
    val ringWidth by animateDpAsState(if (selected) CHOSEN_RING else HAIRLINE, motionSpec<Dp>(Motion.QUICK_MILLIS))
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.surface)
            .border(ringWidth, outline, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        contentAlignment = Alignment.Center,
    ) {
        // Keep a number with its unit in a mirrored row. The first strong character still decides the script direction.
        val style = QuranTheme.typography.label.copy(textDirection = TextDirection.ContentOrLtr)
        QuranText(label, if (fontFamily == null) style else style.copy(fontFamily = fontFamily, lineHeightStyle = SPECIMEN_LINE), color = ink)
    }
}

private val CHOSEN_RING = 1.5.dp
