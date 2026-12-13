package com.example.quran.core.design.components.rows

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.pickers.ChosenRing
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/**
 * One answer among several as a row on the paper, for the choices whose names are long or need a text of their own (the ways of counting the Islamic calendar, the way to count Asr, the
 * night that is short): the [title] in semibold, in the accent for the chosen row, the lines of [content] under it (what the answer means, in a quieter ink), and a [ChosenRing] at the end that
 * fills and takes a tick. The page puts a hairline between the rows and keeps them in one column; the row itself has no margin, the page gives it. The whole row is the target of the tap and
 * a screen reader hears a radio button that is selected or not. [titleStyle] sets the name in a style of its own, for the choice of a font where each name is shown in its face. A control inside [content] (a "Read more") stays a target of its own. Two to five short names are [com.example.quran.core.design.components.controls.selection.UnderlineTabs].
 */
@Composable
fun ChoiceRow(title: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, titleStyle: TextStyle? = null, enabled: Boolean = true, content: @Composable ColumnScope.() -> Unit = {}) {
    val colors = QuranTheme.colors
    val ink by animateColorAsState(if (selected) colors.accent else colors.text, motionSpec<Color>(Motion.QUICK_MILLIS))
    // The ring is level with the first line, not with the middle of the row: the row grows when its text is opened, and the ring stays by the name it belongs to.
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, enabled = enabled, onClick = onClick)
            .padding(vertical = Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            QuranText(title, titleStyle ?: QuranTheme.typography.body.copy(fontWeight = FontWeight.SemiBold), color = ink)
            content()
        }
        ChosenRing(selected, Modifier.align(Alignment.Top))
    }
}
