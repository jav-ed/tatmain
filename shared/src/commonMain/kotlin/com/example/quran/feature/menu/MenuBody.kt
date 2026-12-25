package com.example.quran.feature.menu

import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.pages.SectionRule
import com.example.quran.core.design.components.text.FitText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.layout.isNarrowScreen
import com.example.quran.core.design.theme.QuranTheme

@Composable
internal fun MenuBody(
    reading: ReadingPlace,
    onOpenQuran: () -> Unit,
    sections: MenuSections,
    modifier: Modifier = Modifier,
) {
    val inset = Modifier.padding(horizontal = Spacing.pageSide)
    val heading = Modifier.padding(top = Spacing.m, bottom = Spacing.xs)
    val stacked = isLargeText() || isNarrowScreen()
    Column(modifier.fillMaxWidth()) {
        ReadingBlock(reading, onOpenQuran)
        Column(inset) {
            SectionRule(SharedPagesText.today, heading)
            Today(sections.prayer, sections.calendar, stacked)
            MenuLineRow(sections.qibla)
            sections.duas?.let { MenuLineRow(it) }
            SectionRule(SharedPagesText.yours, heading)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                sections.yours.chunked(if (stacked) 1 else 2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        pair.forEach { MenuLineRow(it, Modifier.weight(1f).fillMaxHeight(), tile = true) }
                    }
                }
            }
            SectionRule(SharedPagesText.aboutTheApp, heading)
            sections.about.forEachIndexed { index, line ->
                if (index > 0) HairlineDivider(Modifier.padding(start = Spacing.xxl))
                MenuLineRow(line)
            }
        }
    }
}

@Composable
private fun Today(prayer: MenuLine, calendar: MenuLine, stacked: Boolean) {
    val colors = QuranTheme.colors
    val panel = Modifier.fillMaxWidth().clip(ControlStyle.featureCard).background(colors.surface)
    if (stacked) {
        Column(panel) {
            DailySummary(prayer, Modifier.fillMaxWidth(), stacked = true)
            HairlineDivider(Modifier.padding(horizontal = Spacing.l))
            DailySummary(calendar, Modifier.fillMaxWidth(), stacked = true)
        }
    } else {
        Row(panel.height(IntrinsicSize.Min)) {
            DailySummary(prayer, Modifier.weight(1f).fillMaxHeight())
            Box(Modifier.padding(vertical = Spacing.m).width(HAIRLINE).fillMaxHeight().background(colors.divider))
            DailySummary(calendar, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun DailySummary(line: MenuLine, modifier: Modifier, stacked: Boolean = false) {
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    Column(modifier.clickable(role = Role.Button, onClick = line.onOpen).padding(Spacing.m)) {
        Row(Modifier.heightIn(min = PORTRAIT_SIDE), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            MenuIcon(line.mark)
            if (stacked) QuranText(line.name, type.body)
            else FitText(line.name, type.body, Modifier.weight(1f, fill = false))
        }
        Spacer(Modifier.height(Spacing.xs))
        line.glance.figure?.let {
            val figure = type.figure.copy(fontSize = 28.sp, lineHeight = 34.sp, textDirection = TextDirection.ContentOrLtr)
            if (stacked) QuranText(it, figure) else FitText(it, figure)
        }
        line.glance.caption?.let {
            if (line.glance.figure == null) QuranText(it, type.body, color = colors.accent)
            else QuranText(it, type.caption, color = colors.textSecondary)
        }
    }
}
