package com.example.quran.feature.calendar.convert

import com.example.quran.core.design.components.cards.PageCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.quran.core.calendar.DateLead
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.StepperRow
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.fields.ValueField
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pickers.TabsSection
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.CalendarPageText
import com.example.quran.core.language.words.CalendarSettingsText
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.feature.calendar.CalendarControl

/**
 * The converter (feature C2): a date of one calendar and the same day in the other, in the reader's count and with the reader's adjustment. The date is set with steppers for the day
 * and the month and a field for the year, so a date that does not exist cannot be made: the day follows the length of the month. The answer is the card of the page. A switch of
 * the "from" choice carries the same day over, so the reader can go there and back. Project_Manag/Docs/Calendar/screens.md.
 */
@Composable
fun ConvertScreen(control: CalendarControl, onOpenSettings: () -> Unit, onBack: () -> Unit) {
    val focus = LocalFocusManager.current
    val settings = control.settings
    val now by rememberNowSeconds(control.clock)
    val today = remember(now) { control.todayAt(now) }
    // The page starts on today in the calendar the reader put first, so a reader who counts by the Hijri calendar finds a Hijri date to change and the Gregorian answer beside it. A count that
    // has no Hijri date for today cannot start there, and the page then starts on the Gregorian date, where its answer says why.
    val start = remember { DateConversion.entryOf(today, hijri = settings.lead == DateLead.Hijri, settings) ?: DateConversion.entryOf(today, hijri = false, settings)!! }
    var fromHijri by rememberSaveable { mutableStateOf(start.fromHijri) }
    var day by rememberSaveable { mutableIntStateOf(start.day) }
    var month by rememberSaveable { mutableIntStateOf(start.month) }
    var year by rememberSaveable { mutableStateOf(start.year) }

    val yearProblem = DateConversion.yearProblem(fromHijri, year, settings.count)
    // The day follows the month: a 31 turns into the last day of a shorter month, and comes back with a longer one. While the year is not a year there is no month to measure.
    val longest = if (fromHijri) HijriDate.MAX_DAYS_IN_MONTH else 31
    val daysInMonth = DateConversion.yearOf(year)?.takeIf { yearProblem == null }?.let { DateConversion.daysInMonth(fromHijri, month, it, settings.count) } ?: longest
    val shownDay = day.coerceAtMost(daysInMonth)
    val entry = DateEntry(fromHijri, shownDay, month, year)

    fun load(next: DateEntry) {
        fromHijri = next.fromHijri
        day = next.day
        month = next.month
        year = next.year
    }

    // A switch carries the same day over when the count can say it, and keeps the fields as they are when it cannot (the answer then says why).
    fun chooseHijri() {
        if (fromHijri) return
        load(DateConversion.sameDayInOther(entry, settings) ?: DateConversion.entryOf(today, hijri = true, settings) ?: error(NO_HIJRI_TODAY))
    }

    fun chooseGregorian() {
        if (!fromHijri) return
        load(DateConversion.sameDayInOther(entry, settings) ?: DateConversion.entryOf(today, hijri = false, settings)!!)
    }

    // The count decides what a date is, so the choices behind it are the symbol of the top bar, as on the month page; the answer under the date says which count it is in.
    PageScaffold(
        title = CalendarPageText.convert,
        onBack = onBack,
        actions = { IconSymbolButton(LucideIcons.SlidersHorizontal, CalendarSettingsText.title, onOpenSettings, tint = QuranTheme.colors.text) },
    ) {
        // The calendar the reader put first comes first.
        val calendars = listOf(settings.lead, settings.lead.other)
        TabsSection(
            title = CalendarPageText.from,
            labels = calendars.map { it.label },
            selected = calendars.indexOfFirst { (it == DateLead.Hijri) == fromHijri },
            onSelect = { if (calendars[it] == DateLead.Hijri) chooseHijri() else chooseGregorian() },
        )

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                QuranText(CalendarPageText.theDate, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText, modifier = Modifier.semantics { heading() })
                TextButton("Today", { DateConversion.entryOf(today, fromHijri, settings)?.let(::load) ?: error(NO_HIJRI_TODAY) })
            }
            DateRow(CalendarPageText.day, shownDay.toString(), shownDay, daysInMonth, CalendarPageText.dayEarlier, CalendarPageText.dayLater) { day = it }
            HairlineDivider()
            DateRow(CalendarPageText.month, monthName(fromHijri, month), month, 12, CalendarPageText.monthEarlier, CalendarPageText.monthLater) { month = it }
            ValueField(
                label = if (fromHijri) CalendarPageText.yearHijri else CalendarPageText.year,
                value = year,
                onValueChange = { typed -> year = typed.filter(Char::isDigit).take(MAX_YEAR_DIGITS) },
                modifier = Modifier.padding(top = Spacing.s),
                hint = if (fromHijri) "1448" else "2026",
                problem = yearProblem,
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
                onDone = { focus.clearFocus() },
            )
        }

        if (yearProblem == null) when (val answer = DateConversion.convert(entry, settings)) {
            is Conversion.Shown -> AnswerCard(answer)
            is Conversion.Problem -> QuranText(answer.message, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
        }

    }
}

// Both rows reserve the same space for their value, even when a short day stands above a long month.
@Composable
private fun DateRow(label: String, value: String, current: Int, last: Int, decreaseLabel: String, increaseLabel: String, onChange: (Int) -> Unit) {
    StepperRow(
        label, value, DATE_VALUE_WIDTH,
        onDecrease = { onChange(current - 1) }, onIncrease = { onChange(current + 1) },
        canDecrease = current > 1, canIncrease = current < last,
        decreaseLabel = decreaseLabel, increaseLabel = increaseLabel,
    )
}

// The answer on the card of the page: the calendar it is in as the small gold label, the date in the serif of the app, and under it the count (or the weekday) and, when the
// date is not backed by two sources, the line that says so.
@Composable
private fun AnswerCard(answer: Conversion.Shown) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    PageCard(Modifier.fillMaxWidth().padding(top = Spacing.s)) {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(answer.label, typography.label, color = colors.ornamentText)
            QuranText(answer.date, typography.title)
            QuranText(answer.detail, typography.caption, color = colors.textSecondary)
            answer.note?.let { QuranText(it, typography.caption, color = colors.textSecondary, modifier = Modifier.padding(top = Spacing.s)) }
        }
    }
}

private fun monthName(hijri: Boolean, month: Int): String = if (hijri) HijriDate.MONTH_NAMES[month - 1] else TimeText.monthName(month)

private const val MAX_YEAR_DIGITS = 4
private val NO_HIJRI_TODAY: String get() = CalendarPageText.noHijriToday

private val DATE_VALUE_WIDTH = 132.dp
