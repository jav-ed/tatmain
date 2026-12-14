package com.example.quran.feature.personal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * What a page of the reader's own things says while it holds nothing yet: the icon of the feature in gold, a short title in the serif and one sentence that tells how a first thing
 * gets here. It is the same on every such page (saved ayat, notes, collections), so an empty page looks like a beginning and not like a fault.
 */
@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(top = Spacing.xxl), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        LucideIcon(icon, QuranTheme.colors.ornament, size = 40.dp)
        QuranText(title, QuranTheme.typography.title)
        QuranText(body, QuranTheme.typography.body.copy(textDirection = TextDirection.ContentOrLtr), color = QuranTheme.colors.textSecondary)
    }
}
