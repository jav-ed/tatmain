package com.example.quran.feature.calendar.days

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.text.ExplainedText
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.Step
import com.example.quran.core.design.components.controls.StepHeader
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.feature.calendar.CalendarControl
import com.example.quran.feature.calendar.CalendarView
import com.example.quran.feature.calendar.CalendarWords
import com.example.quran.feature.calendar.YearView

private const val NO_YEAR = 0

/**
 * The days that matter of one Hijri year (feature C6), in the order they fall, with the year to move back and forth and the days that are over for the year set quiet. It opens on
 * the year of today in the reader's count. The explanation of why a date can be a day away is one text for the whole page, with the longer one hidden until asked.
 */
@Composable
fun SpecialDaysScreen(control: CalendarControl, onOpenSettings: () -> Unit, onBack: () -> Unit) {
    val now by rememberNowSeconds(control.clock)
    val today = remember(now) { control.todayAt(now) }
    var chosen by rememberSaveable { mutableIntStateOf(NO_YEAR) }
    val settings = control.settings
    val view = remember(chosen, today, settings) { CalendarView.yearOf(chosen.takeIf { it != NO_YEAR }, today, settings) }
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    // The count decides the dates of the year, so the choices behind it are the symbol of the top bar, as on the month page.
    PageScaffold(
        title = "The days that matter",
        onBack = onBack,
        actions = { IconSymbolButton(LucideIcons.SlidersHorizontal, "Calendar settings", onOpenSettings, tint = colors.text) },
    ) {
        when (view) {
            is YearView.Unavailable -> {
                QuranText(view.message, typography.body, color = colors.textSecondary)
                TextButton("Change the way of counting", onOpenSettings, atStart = true)
            }
            is YearView.Shown -> {
                StepHeader(
                    titleStyle = typography.entry,
                    previous = Step("Previous year", view.hasPrevious, onClick = { chosen = view.year - 1 }),
                    next = Step("Next year", view.hasNext, onClick = { chosen = view.year + 1 }),
                    title = { QuranText("${view.year} AH", typography.entry, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() }) },
                ) {
                    QuranText(TimeText.monthSpan(view.first, view.last), typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
                }
                ExplainedText(
                    short = "The days as the sources give them, in your count: ${CalendarWords.countLine(settings)}. Where the sources give more than one date for a day, every one of them is shown.",
                    long = "Communities that begin a month by sighting the moon can keep a day a day earlier or later than a calendar that is counted. " +
                        "To follow your own community, choose the adjustment under Calendar settings: it moves every Hijri date of the app by the same days.",
                    textStyle = typography.caption,
                    shortColor = colors.textSecondary,
                )
                // The year is read month by month: the Hijri month is the heading, said once over its days, so the figure column holds the day alone.
                val columnWidth = rememberDayColumnWidth(months = false)
                view.entries.groupBy { it.day.rule.month }.forEach { (month, entries) ->
                    PageSection(HijriDate.MONTH_NAMES[month - 1]) {
                        Column {
                            entries.forEachIndexed { index, entry ->
                                if (index > 0) HairlineDivider()
                                SpecialDayRow(entry, today, columnWidth, columnMonth = false)
                            }
                        }
                    }
                }
            }
        }
    }
}
