package com.example.quran.feature.calendar.convert

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.calendar.DateLead
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.Stepper
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.cards.DeepCardSurface
import com.example.quran.core.design.components.fields.ValueField
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pickers.TabsSection
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.feature.calendar.CalendarControl

/**
 * The converter (feature C2): a date of one calendar and the same day in the other, in the reader's count and with the reader's adjustment. The date is set with steppers for the day
 * and the month and a field for the year, so a date that does not exist cannot be made: the day follows the length of the month. The answer is the deep card of the page. A switch of
 * the "from" choice carries the same day over, so the reader can go there and back. Project_Manag/Docs/Calendar/screens.md.
 */
@Composable
fun ConvertScreen(control: CalendarControl, onOpenSettings: () -> Unit, onBack: () -> Unit) {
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
        title = "Convert a date",
        onBack = onBack,
        actions = { IconSymbolButton(LucideIcons.SlidersHorizontal, "Calendar settings", onOpenSettings, tint = QuranTheme.colors.text) },
    ) {
        // The calendar the reader put first comes first.
        val calendars = listOf(settings.lead, settings.lead.other)
        TabsSection(
            title = "From",
            labels = calendars.map { it.label },
            selected = calendars.indexOfFirst { (it == DateLead.Hijri) == fromHijri },
            onSelect = { if (calendars[it] == DateLead.Hijri) chooseHijri() else chooseGregorian() },
        )

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                QuranText("The date", QuranTheme.typography.label, color = QuranTheme.colors.ornamentText, modifier = Modifier.semantics { heading() })
                TextButton("Today", { DateConversion.entryOf(today, fromHijri, settings)?.let(::load) ?: error(NO_HIJRI_TODAY) })
            }
            DateRow("Day", shownDay.toString(), "Day earlier", "Day later", { day = (shownDay - 1).coerceAtLeast(1) }, { day = (shownDay + 1).coerceAtMost(daysInMonth) })
            HairlineDivider()
            DateRow("Month", monthName(fromHijri, month), "Month earlier", "Month later", { month = (month - 1).coerceAtLeast(1) }, { month = (month + 1).coerceAtMost(12) })
            ValueField(
                label = if (fromHijri) "Year (AH)" else "Year",
                value = year,
                onValueChange = { typed -> year = typed.filter(Char::isDigit).take(MAX_YEAR_DIGITS) },
                modifier = Modifier.padding(top = Spacing.s),
                hint = if (fromHijri) "1448" else "2026",
                problem = yearProblem,
                keyboardType = KeyboardType.Number,
            )
        }

        if (yearProblem == null) when (val answer = DateConversion.convert(entry, settings)) {
            is Conversion.Shown -> AnswerCard(answer)
            is Conversion.Problem -> QuranText(answer.message, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
        }

    }
}

// One line of the date: the name of the part at the start, the stepper at the end.
@Composable
private fun DateRow(label: String, value: String, decreaseLabel: String, increaseLabel: String, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        QuranText(label, QuranTheme.typography.body, modifier = Modifier.weight(1f))
        // One width for the value of every line, so the two buttons of the day and of the month stand one above the other whatever the name of the month ("10", "Jumada al-Thani").
        Stepper(value, onDecrease, onIncrease, decreaseLabel = decreaseLabel, increaseLabel = increaseLabel, valueWidth = DATE_VALUE_WIDTH, atEnd = true)
    }
}

// The answer on the deep card of the page: the calendar it is in as the small gold label, the date in the serif of the app, and under it the count (or the weekday) and, when the
// date is not backed by two sources, the line that says so.
@Composable
private fun AnswerCard(answer: Conversion.Shown) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    DeepCardSurface(Modifier.fillMaxWidth().padding(top = Spacing.s).clip(RoundedCornerShape(20.dp))) {
        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(answer.label, typography.label, color = colors.heroOrnament)
            QuranText(answer.date, typography.entry.copy(fontSize = 30.sp, lineHeight = 36.sp), color = colors.onHero)
            QuranText(answer.detail, typography.caption, color = colors.heroQuiet)
            answer.note?.let { QuranText(it, typography.caption, color = colors.heroQuiet, modifier = Modifier.padding(top = Spacing.s)) }
        }
    }
}

private fun monthName(hijri: Boolean, month: Int): String = if (hijri) HijriDate.MONTH_NAMES[month - 1] else TimeText.monthName(month)

private const val MAX_YEAR_DIGITS = 4
private const val NO_HIJRI_TODAY = "The count has no Hijri date for today, so the converter has nowhere to start. Choose another way of counting under Calendar settings."

private val DATE_VALUE_WIDTH = 132.dp
