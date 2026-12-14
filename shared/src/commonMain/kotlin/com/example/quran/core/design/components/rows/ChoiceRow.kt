package com.example.quran.core.design.components.rows

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.pickers.ChosenRing
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/**
 * A single answer with room for an explanation or a font specimen. [ChoiceRows] groups related answers.
 * Keep the whole row selectable and any nested action, such as Read more, separately reachable.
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
            .heightIn(min = Spacing.touchTarget)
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

/** Give mutually exclusive rows one accessibility group. Extra actions inside a row retain their own focus. */
@Composable
fun <T> ChoiceRows(
    choices: List<T>,
    modifier: Modifier = Modifier,
    hasGroupNote: Boolean = false,
    row: @Composable (T) -> Unit,
) {
    Column(modifier.selectableGroup()) {
        choices.forEachIndexed { index, choice ->
            if (index > 0) HairlineDivider()
            row(choice)
        }
        // This line separates a note about the whole group from the last answer.
        if (hasGroupNote && choices.isNotEmpty()) HairlineDivider()
    }
}
