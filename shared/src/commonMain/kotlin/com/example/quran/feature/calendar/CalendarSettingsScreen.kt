package com.example.quran.feature.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.quran.core.calendar.DateLead
import com.example.quran.core.calendar.WeekStart
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.dateLines
import com.example.quran.core.design.components.controls.Stepper
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.selection.SegmentedTabs
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.rows.ChoiceRows
import com.example.quran.core.design.components.text.ExplainedText
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.CalendarNoticesText
import com.example.quran.core.language.words.CalendarSettingsText
import com.example.quran.core.time.rememberNowSeconds

/**
 * The choices behind the dates (features C3 and C4), each in the control that fits it (N11): the calendar that comes first and the day the week begins on are a few short names, so
 * underline tabs; the ways of counting have long names and a text each, so rows with a ring, the chosen one with its longer text behind "Read more" and the range it can state; the
 * adjustment is a step along a line of five days, so a stepper that says it in words (earlier or later, never a sign). A line under the adjustment shows what today is in the count as it
 * is now, so the reader sees what a choice does before leaving the page.
 */
@Composable
fun CalendarSettingsScreen(control: CalendarControl, onBack: () -> Unit, onOpenNotices: (() -> Unit)? = null) {
    val settings = control.settings
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val now by rememberNowSeconds(control.clock)
    val today = remember(now) { control.todayAt(now) }
    PageScaffold(title = CalendarSettingsText.title, onBack = onBack) {
        PageSection(CalendarSettingsText.first) {
            SegmentedTabs(DateLead.entries.map { it.label }, selected = settings.lead.ordinal, onSelect = { control.change { s -> s.copy(lead = DateLead.entries[it]) } })
            QuranText(CalendarSettingsText.firstAbout, typography.caption, color = colors.textSecondary)
            // What the choice does, shown on today: the date that leads in the ink of the page, the other one under it.
            val today = settings.dateLines(control.todayAt(now))
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                QuranText(CalendarSettingsText.todayReads, typography.caption, color = colors.textSecondary)
                QuranText(today.headline, typography.body, color = colors.text)
                today.other?.let { QuranText(it, typography.caption, color = colors.textSecondary) }
            }
        }

        PageSection(CalendarSettingsText.counting) {
            // The chosen calculation explains its range directly below its name.
            ChoiceRows(HijriCount.entries) { count ->
                val chosen = settings.count == count
                ChoiceRow(count.displayName, chosen, { control.change { it.copy(count = count) } }) {
                    // The years a count can state are said in its own row: under the list they read as the words of the last row, whichever was chosen.
                    if (chosen) ExplainedText(CalendarWords.countShort(count), CalendarWords.countLong(count), textStyle = typography.caption, shortColor = colors.textSecondary, detail = CalendarWords.rangeLine(count))
                    else QuranText(CalendarWords.countShort(count), typography.caption, color = colors.textSecondary)
                }
            }
        }

        PageSection(CalendarSettingsText.adjust) {
            QuranText(CalendarSettingsText.adjustAsk, typography.body)
            QuranText(CalendarSettingsText.adjustHow, typography.caption, color = colors.textSecondary)
            // Earlier on the left and later on the right, so the buttons read from the left like a line of time. The sign of the setting is the converter's: +1 puts the date a day ahead, which is
            // a month that begins earlier. The value stops at the limit like the other steppers.
            val days = settings.adjustmentDays
            val limit = HijriConverter.MAX_ADJUSTMENT_DAYS
            Stepper(
                valueText = CalendarWords.adjustment(days),
                onDecrease = { control.change { it.copy(adjustmentDays = days + 1) } },
                onIncrease = { control.change { it.copy(adjustmentDays = days - 1) } },
                canDecrease = days < limit,
                canIncrease = days > -limit,
                decreaseLabel = CalendarSettingsText.dayEarlier,
                increaseLabel = CalendarSettingsText.dayLater,
                valueWidth = ADJUSTMENT_WIDTH,
                atStart = true,
            )
            // The date is the answer, so it is the one thing in body size and the ink; the words round it are quiet and small, which also keeps the line on one line ("count." stood alone
            // on a second one at 360 dp). The text is the same sentence, so a screen reader and a test read it whole.
            val date = CalendarView.todayDate(today, settings)
            if (date == null) QuranText(CalendarView.todayLine(today, settings), typography.body, color = colors.text)
            else {
                val quiet = SpanStyle(fontSize = typography.caption.fontSize, color = colors.textSecondary)
                val line = CalendarView.todayLine(today, settings)
                QuranText(buildAnnotatedString {
                    withStyle(quiet) { append(line.substringBefore(date)) }
                    append(date)
                    withStyle(quiet) { append(line.substringAfter(date)) }
                }, typography.body, color = colors.text)
            }
            QuranText(CalendarSettingsText.shiftAbout, typography.caption, color = colors.textSecondary)
        }

        PageSection(CalendarSettingsText.weekBegins) {
            SegmentedTabs(WeekStart.entries.map { it.label }, selected = settings.weekStart.ordinal, onSelect = { control.change { s -> s.copy(weekStart = WeekStart.entries[it]) } })
        }
        PageSection(CalendarSettingsText.moon) {
            SwitchRow(CalendarSettingsText.moonEveryDay, settings.dayMoons, { on -> control.change { it.copy(dayMoons = on) } }, description = CalendarSettingsText.moonAbout)
        }
        if (onOpenNotices != null) PageSection(CalendarNoticesText.name) {
            TextButton(CalendarNoticesText.choose, onOpenNotices, atStart = true)
            QuranText(CalendarNoticesText.about, typography.caption, color = colors.textSecondary)
        }
    }
}

// Wide enough for the longest of the five words ("2 days earlier") at a large text size too, so the two buttons stay where they are as the value changes.
private val ADJUSTMENT_WIDTH = 150.dp
