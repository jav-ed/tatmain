package com.example.quran.feature.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.pages.RosettePaper
import com.example.quran.core.design.components.rows.parts.RowChevron
import com.example.quran.core.design.components.text.FitText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.marks.quran.QuranMark
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.PageNames
import com.example.quran.core.model.ReadingWords

/** A single piece of paper with two independent actions. The seam shows progress through this surah. */
@Composable
internal fun ReadingBlock(reading: ReadingPlace, onOpenQuran: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val shape = ControlStyle.featureCard
    val paper = Brush.linearGradient(listOf(colors.tintedPaper, colors.surface))
    Box(modifier.fillMaxWidth().clip(shape).background(paper).border(HAIRLINE, colors.divider, shape)) {
        RosettePaper(Modifier.matchParentSize(), single = true)
        Column {
            Resume(reading)
            Box(Modifier.padding(horizontal = Spacing.l).fillMaxWidth().height(Spacing.xxs).background(colors.divider)) {
                Spacer(Modifier.fillMaxWidth(reading.progress).height(Spacing.xxs).background(colors.ornament))
            }
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpenQuran)
                    .heightIn(min = Spacing.controlHeight).padding(horizontal = Spacing.l, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                QuranMark()
                QuranText(PageNames.ALL_SURAHS, QuranTheme.typography.compactEntry, Modifier.weight(1f))
                RowChevron()
            }
        }
    }
}

@Composable
private fun Resume(reading: ReadingPlace) {
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    // Keep both names intact when large type would squeeze them into narrow columns.
    val stacked = isLargeText()
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = reading.onOpen)
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Column(Modifier.weight(if (stacked) 1f else .56f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(if (reading.position == null) ReadingWords.START else ReadingWords.CONTINUE, type.label, color = colors.ornamentText)
            if (stacked) FitText(reading.arabicName, type.surahTitle, Modifier.fillMaxWidth(), textAlign = TextAlign.End)
            FitText(reading.name, type.brand, Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
            reading.position?.let { QuranText(it, type.caption, color = colors.textSecondary) }
        }
        if (!stacked) FitText(reading.arabicName, type.surahTitle, Modifier.weight(.44f), textAlign = TextAlign.Center)
        LucideIcon(LucideIcons.ArrowRight, colors.text, size = IconSize.action)
    }
}
