package com.example.quran.core.design.components.rows.parts

import androidx.compose.runtime.Composable
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme

/** The fine chevron at the end of a row that opens something: small and in the quiet ink, so it is read as a sign and not as a button. It points the other way in right to left. */
@Composable
fun RowChevron() {
    LucideIcon(LucideIcons.ChevronRight, QuranTheme.colors.textSecondary, size = IconSize.small)
}
