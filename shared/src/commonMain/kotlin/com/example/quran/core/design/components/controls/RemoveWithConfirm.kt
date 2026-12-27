package com.example.quran.core.design.components.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedActionsText

/**
 * A way to take away something the reader wrote, in two steps so one slip of the thumb does not lose it: the bin button first, then a question
 * with a clear answer either way. [description] names the bin button for a screen reader (say what goes: "Delete this note"). A page that wants a line of words
 * as the first step instead of the bin (Stop this goal) gives it as [trigger], which calls `ask` when it is tapped.
 */
@Composable
fun RemoveWithConfirm(description: String, question: String, onConfirm: () -> Unit, modifier: Modifier = Modifier, action: String = SharedActionsText.delete, trigger: (@Composable (ask: () -> Unit) -> Unit)? = null) {
    var asking by rememberSaveable(description) { mutableStateOf(false) }
    if (!asking) {
        if (trigger == null) IconSymbolButton(LucideIcons.Trash, description, { asking = true }, modifier) else trigger { asking = true }
        return
    }
    RemovalQuestion(question, action, onKeep = { asking = false }, onConfirm = {
        asking = false
        onConfirm()
    }, modifier = modifier)
}

/** The question occupies its own line. A second tap where the trigger was cannot confirm the deletion. */
@Composable
fun RemovalQuestion(
    question: String,
    action: String,
    onKeep: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    subject: String? = null,
) {
    val ticks = rememberTicks()
    val type = QuranTheme.typography
    Column(modifier.fillMaxWidth().padding(vertical = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        val title = if (subject == null) type.entry else type.title
        QuranText(question, title.copy(textDirection = TextDirection.ContentOrLtr), Modifier.semantics {
            heading()
            liveRegion = LiveRegionMode.Polite
        })
        if (subject != null) QuranText(subject, type.body.copy(textDirection = TextDirection.ContentOrLtr), color = QuranTheme.colors.textSecondary)
        FlowRow(
            Modifier.fillMaxWidth().padding(top = Spacing.s),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            // The first focusable control in a dialog must be the safe choice.
            PrimaryButton(SharedActionsText.keep, onKeep, icon = LucideIcons.Check)
            TextButton(action, {
                ticks.removed()
                onConfirm()
            }, Modifier.heightIn(min = Spacing.touchTarget))
        }
    }
}
