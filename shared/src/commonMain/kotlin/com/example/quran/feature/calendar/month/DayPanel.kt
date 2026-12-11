package com.example.quran.feature.calendar.month

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.calendar.DayCell
import com.example.quran.core.calendar.SpecialDay
import com.example.quran.core.design.components.text.ExplainedText
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.calendar.CalendarWords

/**
 * What the selected day is: the weekday as the small gold label and the date the reader put first as the title under it, the other calendar under that with the count the Hijri date
 * is in (so a reader never takes it for the only way to count), a line when the date is not confirmed, and each day that matters on it with the source's note and a short text, the
 * longer one hidden until asked. The way back to today is at the end of the label line, which keeps its height whether the button is there or not, so nothing below it moves. A day
 * with nothing on it has only its dates. The weekday and the date used to be one title of 20 sp that broke before its year ("Today, Wednesday 10 Jumada al-Ula" over "1448").
 */
@Composable
fun DayPanel(cell: DayCell, special: List<SpecialDay>, settings: CalendarSettings, isToday: Boolean, onToday: (() -> Unit)?) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        HairlineDivider()
        // The day is told with the calendar the reader put first leading, the other one under it with the count the Hijri date is in.
        val lines = DateLines.of(cell.gregorian, cell.hijri, settings.lead)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            // The label and the date are one heading for a screen reader, which reads "Today, Wednesday" and then the date; the button beside them is a target of its own.
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }) {
                Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.CenterStart) {
                    QuranText(if (isToday) "Today, ${lines.weekday}" else lines.weekday, typography.label, color = colors.ornamentText)
                }
                QuranText(lines.lead, typography.entry)
            }
            if (onToday != null) TextButton("Today", onToday)
        }
        QuranText("${lines.other} · ${CalendarWords.countLine(settings)}", typography.body, color = colors.textSecondary)
        if (!cell.confirmed) CalendarWords.notConfirmed(settings.count)?.let { QuranText(it, typography.caption, color = colors.textSecondary) }
        special.forEach { SpecialDayBlock(it, settings) }
    }
}

@Composable
private fun SpecialDayBlock(day: SpecialDay, settings: CalendarSettings) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val (short, long) = CalendarWords.dayExplanation(day, settings)
    Column(Modifier.fillMaxWidth().padding(top = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        // An entry in the accent: the name of the day is the point of the panel, but at 28 sp it stood larger than the date it belongs to.
        QuranText(day.name, typography.entry, color = colors.accent)
        QuranText(CalendarWords.hijriWhen(day), typography.caption, color = colors.textSecondary)
        day.note?.let { QuranText(it, typography.caption, color = colors.textSecondary) }
        ExplainedText(short, long, textStyle = typography.caption, shortColor = colors.textSecondary)
    }
}
