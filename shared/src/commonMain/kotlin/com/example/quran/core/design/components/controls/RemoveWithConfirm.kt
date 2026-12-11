package com.example.quran.core.design.components.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.components.text.QuranText

/**
 * A way to take away something the reader wrote, in two steps so one slip of the thumb does not lose it: the bin button first, then a question
 * with a clear answer either way. [description] names the bin button for a screen reader (say what goes: "Delete this note"). A page that wants a line of words
 * as the first step instead of the bin (Stop this goal) gives it as [trigger], which calls `ask` when it is tapped.
 */
@Composable
fun RemoveWithConfirm(description: String, question: String, onConfirm: () -> Unit, modifier: Modifier = Modifier, trigger: (@Composable (ask: () -> Unit) -> Unit)? = null) {
    var asking by remember { mutableStateOf(false) }
    val ticks = rememberTicks()
    if (!asking) {
        if (trigger == null) IconSymbolButton(LucideIcons.Trash, description, { asking = true }, modifier) else trigger { asking = true }
        return
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
        QuranText(question, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
        TextButton("Delete", {
            ticks.removed()
            onConfirm()
        })
        TextButton("Keep", { asking = false })
    }
}
