package com.example.quran.core.design.components.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme

/**
 * The one quiet ask of a screen about something it uses and the phone does not have yet (smart capture, Project_Manag/Docs/Design/Navigation/downloads_Center.md): what is missing in a
 * sentence with its size, the word that goes on, and "Not now", which the app remembers. It is a card in the page, never a sheet over the content the reader came for, and the action
 * leads to the ask with the source and the terms: nothing starts from this card itself. With a large text the two buttons stand one under the other so neither is cut.
 */
@Composable
fun NeedBanner(icon: ImageVector, title: String, detail: String, actionWords: String, onAction: () -> Unit, onNotNow: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Row(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(Spacing.l)).background(colors.surface).padding(Spacing.l),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        LucideIcon(icon, colors.textSecondary, size = 24.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(title, typography.body.copy(fontWeight = FontWeight.SemiBold))
            NoWidowText(detail, typography.caption, color = colors.textSecondary)
            if (isLargeText()) {
                Column(Modifier.padding(top = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    PrimaryButton(actionWords, onAction, Modifier.fillMaxWidth())
                    TextButton("Not now", onNotNow, Modifier.fillMaxWidth())
                }
            } else {
                Row(Modifier.padding(top = Spacing.s), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    PrimaryButton(actionWords, onAction)
                    TextButton("Not now", onNotNow)
                }
            }
        }
    }
}
