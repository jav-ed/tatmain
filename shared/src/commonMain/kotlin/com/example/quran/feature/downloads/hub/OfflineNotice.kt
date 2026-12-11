package com.example.quran.feature.downloads.hub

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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/** Said in words when the phone has no connection: what still works and what waits. It never offers an action that looks live (Project_Manag/Docs/Design/Navigation/downloads_Center.md). */
@Composable
internal fun OfflineNotice() {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(Spacing.l)).background(colors.surface).padding(Spacing.l).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        LucideIcon(LucideIcons.WifiOff, colors.textSecondary, size = 24.dp)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText("No connection right now", typography.body.copy(fontWeight = FontWeight.SemiBold))
            NoWidowText("Everything on this phone still works. Downloads carry on when you are online.", typography.caption, color = colors.textSecondary)
        }
    }
}
