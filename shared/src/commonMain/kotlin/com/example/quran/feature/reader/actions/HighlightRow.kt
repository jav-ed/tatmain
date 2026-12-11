package com.example.quran.feature.reader.actions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.SymbolButton
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.personal.HighlightColor
import com.example.quran.feature.reader.marks.hue

/**
 * The colours an ayah can be marked with (feature P5), one chip each. The chip of the colour the ayah has shows a ring and a check, and a tap on it
 * takes the mark away, so there is one way to put a mark and one to remove it. Each chip says its colour in words, for a screen reader and for a reader who tells the hues apart badly.
 */
@Composable
internal fun HighlightRow(selected: HighlightColor?, onPick: (HighlightColor?) -> Unit) {
    val colors = QuranTheme.colors
    // As much room above as a row of the sheet has, and a little under the chips, whose touch targets are larger than they look.
    Column(Modifier.fillMaxWidth().padding(top = Spacing.m, bottom = Spacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { LucideIcon(LucideIcons.Palette, colors.accent, size = 22.dp) }
            QuranText(text = "Highlight", style = QuranTheme.typography.body)
        }
        // The chips start under the label, 24 for the icon and the gap after it.
        Row(Modifier.padding(start = Spacing.m + 24.dp), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            for (color in HighlightColor.entries) {
                val chosen = color == selected
                SymbolButton(
                    description = if (chosen) "Remove the ${color.label.lowercase()} highlight" else "Highlight ${color.label.lowercase()}",
                    onClick = { onPick(if (chosen) null else color) },
                ) {
                    Box(
                        modifier = Modifier.size(30.dp).clip(CircleShape).background(color.hue()).then(if (chosen) Modifier.border(3.dp, colors.text, CircleShape) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (chosen) LucideIcon(LucideIcons.Check, CHECK_ON_HUE, size = 16.dp)
                    }
                }
            }
        }
    }
}

// The hues are all mid-light, so a dark check reads on every one of them in every theme.
private val CHECK_ON_HUE = Color(0xFF1B1B1B)
