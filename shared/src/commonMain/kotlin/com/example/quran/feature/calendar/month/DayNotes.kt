package com.example.quran.feature.calendar.month

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DayCell
import com.example.quran.core.calendar.SpecialDay
import com.example.quran.core.design.components.text.ExplainedText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.calendar.CalendarWords

/**
 * What there is to say about the selected day under the grid: a line when its date is not confirmed, and each day that matters on it with the source's note and a short text, the longer one
 * hidden until asked. Its dates stand in the sky over the grid, so a day with nothing on it has nothing here.
 */
@Composable
internal fun DayNotes(cell: DayCell, special: List<SpecialDay>, settings: CalendarSettings) {
    val notConfirmed = if (cell.confirmed) null else CalendarWords.notConfirmed(settings.count)
    if (notConfirmed == null && special.isEmpty()) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        notConfirmed?.let { QuranText(it, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary) }
        special.forEach { SpecialDayBlock(it, settings) }
    }
}

@Composable
private fun SpecialDayBlock(day: SpecialDay, settings: CalendarSettings) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val (short, long) = CalendarWords.dayExplanation(day, settings)
    Column(Modifier.fillMaxWidth().padding(top = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        // An entry in the gold of its number in the grid: the name of the day is the point of the block, but at 28 sp it stood larger than the date it belongs to.
        QuranText(day.name, typography.entry, color = colors.ornamentText)
        QuranText(CalendarWords.hijriWhen(day), typography.caption, color = colors.textSecondary)
        day.note?.let { QuranText(it, typography.caption, color = colors.textSecondary) }
        ExplainedText(short, long, textStyle = typography.caption, shortColor = colors.textSecondary)
    }
}
