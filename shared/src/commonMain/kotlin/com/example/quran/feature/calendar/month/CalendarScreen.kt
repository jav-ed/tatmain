package com.example.quran.feature.calendar.month

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.HijriMonth
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.SystemBarsFor
import com.example.quran.core.language.words.CalendarPageText
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.feature.calendar.CalendarControl
import com.example.quran.feature.calendar.CalendarView
import com.example.quran.feature.calendar.ComingView
import com.example.quran.feature.calendar.MonthView
import com.example.quran.feature.calendar.month.sky.CalendarSky
import com.example.quran.feature.calendar.month.sky.SKY_BAR
import com.example.quran.feature.calendar.month.sky.SkyBar

/**
 * The calendar page (features C5 to C7): the selected day under its moon and the days left until Ramadan in the night sky at the top ([CalendarSky]), the month as a grid with the Hijri and the
 * Gregorian days together, what there is to say about the selected day, the days that matter that are coming, and the ways to the whole year of them and to the choices behind the dates.
 * The day that is selected decides the month, so a change of the count moves the month along with the day instead of leaving the reader in a month that no longer fits.
 * Project_Manag/Docs/Calendar/screens.md.
 */
@Composable
fun CalendarScreen(control: CalendarControl, onOpenDays: () -> Unit, onOpenConvert: () -> Unit, onOpenSettings: () -> Unit, onBack: () -> Unit) {
    val now by rememberNowSeconds(control.clock)
    val today = remember(now) { control.todayAt(now) }
    // A prepared page may first be opened after midnight. Follow today until the reader selects another day.
    var selectedEpoch by rememberSaveable { mutableStateOf<Long?>(null) }
    val selected = selectedEpoch?.let { CalendarDay.fromEpochDay(it) } ?: today
    val settings = control.settings
    val view = remember(selected, settings) { CalendarView.monthOf(selected, settings) }
    val coming = remember(today, settings) { CalendarView.comingFrom(today, settings) }
    val select = { day: CalendarDay -> selectedEpoch = day.epochDay.takeIf { day != today } }

    val scroll = rememberScrollState()
    var skyHeight by remember { mutableIntStateOf(0) }
    // Home composes this page before it is opened. Only a page that has a place on the screen may set the system bars.
    var placed by remember { mutableStateOf(false) }
    val underSky by remember { derivedStateOf { scroll.value < skyHeight * SKY_LEFT } }
    val overSky = view is MonthView.Shown && underSky
    if (placed && overSky) SystemBarsFor(isDark = true, navigationIsDark = QuranTheme.colors.isDark)

    Box(Modifier.fillMaxSize().background(QuranTheme.colors.background).onPlaced { placed = true }) {
        // The page ends above the navigation bar like every other page: three buttons drawn over the list made both unreadable.
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)).verticalScroll(scroll), horizontalAlignment = Alignment.CenterHorizontally) {
            when (view) {
                is MonthView.Unavailable -> Spacer(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)).height(SKY_BAR))
                is MonthView.Shown -> {
                    val cell = requireNotNull(view.grid.cellOf(selected)) { "The selected day $selected is not in the month it chose" }
                    CalendarSky(cell, today, settings, Modifier.onSizeChanged { skyHeight = it.height })
                }
            }
            Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).widthIn(max = Spacing.readingColumn).fillMaxWidth()) {
                if (view is MonthView.Shown) MonthSection(view, today, selected, settings, select)
                Column(Modifier.padding(horizontal = Spacing.pageSide).padding(top = Spacing.l, bottom = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
                    when (view) {
                        is MonthView.Unavailable -> UnavailableBlock(view.message, onToday = { select(today) }, onOpenSettings = onOpenSettings)
                        is MonthView.Shown -> DayNotes(view.grid.cellOf(selected)!!, view.special[selected].orEmpty(), settings)
                    }
                    // When the day is outside the count and today is too, the page has said why once: the coming days would only say it again.
                    if (!(view is MonthView.Unavailable && coming is ComingView.Unavailable)) ComingDaysSection(coming, today, onPick = select)
                    // The whole year is the end of the list of the coming days, so it is a link under it and not a row of its own.
                    TextButton(CalendarPageText.allDays, onOpenDays, atStart = true)
                    HairlineDivider()
                    MenuRow(CalendarPageText.convert, CalendarPageText.convertLine, onOpenConvert, icon = LucideIcons.ArrowLeftRight)
                }
            }
        }
        SkyBar(scrolled = { scroll.value }, overSky, onBack, onToday = if (selected == today || view is MonthView.Unavailable) null else ({ select(today) }), onOpenSettings = onOpenSettings)
    }
}

// The month between the names of its neighbours, with the days under the names of the week.
@Composable
private fun MonthSection(view: MonthView.Shown, today: CalendarDay, selected: CalendarDay, settings: CalendarSettings, onSelect: (CalendarDay) -> Unit) {
    val month = view.grid.month
    val open = { target: HijriMonth -> if (target != month) onSelect(CalendarView.dayIn(target, selected, today, settings)) }
    Column(Modifier.fillMaxWidth().padding(top = Spacing.s)) {
        Column(Modifier.padding(horizontal = Spacing.pageSide)) {
            MonthStrip(month, if (view.hasPrevious) month.previous() else null, if (view.hasNext) month.next() else null, open)
            WeekdayHeads(settings.weekStart)
        }
        MonthPager(month, today, selected, settings, open, onSelect)
    }
}

// The bar turns to the page once this much of the sky has gone under it: what is left then is the empty foot of the sky.
private const val SKY_LEFT = 0.72f

// The count cannot answer for the day that is selected: the page says why in the count's own words, offers today and the choice of the count, and shows no month.
@Composable
private fun UnavailableBlock(message: String, onToday: () -> Unit, onOpenSettings: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        // An entry, not the size of the title of the page: at 28 sp the phrase broke and left "count" alone on a second line.
        QuranText(CalendarPageText.dayOutside, QuranTheme.typography.entry, modifier = Modifier.semantics { heading() })
        QuranText(message, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
        PrimaryButton(CalendarPageText.backToToday, onToday)
        TextButton(CalendarPageText.changeCount, onOpenSettings, atStart = true)
    }
}
