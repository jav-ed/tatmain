package com.example.quran.feature.calendar.month

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.calendar.MonthGrid
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.Step
import com.example.quran.core.design.components.controls.StepHeader
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.time.TimeText
import com.example.quran.core.calendar.MonthNames

/**
 * The top of the month page: the arrows that move one month, and between them the name of the Hijri month with its year and its Arabic name, and under it the Gregorian months
 * the days of it fall in. An arrow that has no month to go to stays in its place, dimmed and switched off for a screen reader, so the name does not move.
 */
@Composable
fun MonthHeader(grid: MonthGrid, hasPrevious: Boolean, hasNext: Boolean, onPrevious: () -> Unit, onNext: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    // The name is an entry and not a title (22 sp, like the month of the prayer times): at 28 sp, between two arrows, "Jumada al-Ula 1448" broke before its year, and it stood as loud as the title of the page.
    StepHeader(
        titleStyle = typography.entry,
        previous = Step("Previous month", hasPrevious, onPrevious),
        next = Step("Next month", hasNext, onNext),
        title = { QuranText(grid.month.toString(), typography.entry, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() }) },
    ) {
        QuranText(MonthNames.arabic(grid.month.month), typography.arabicWords.copy(fontSize = typography.body.fontSize * 1.25f, lineHeight = typography.body.fontSize * 2.2f, fontWeight = FontWeight.Normal), color = colors.textSecondary, textAlign = TextAlign.Center)
        QuranText(TimeText.monthSpan(grid.first, grid.last), typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
    }
}
