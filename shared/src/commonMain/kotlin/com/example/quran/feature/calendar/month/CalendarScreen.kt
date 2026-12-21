package com.example.quran.feature.calendar.month

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.feature.calendar.CalendarControl
import com.example.quran.feature.calendar.CalendarView
import com.example.quran.feature.calendar.ComingView
import com.example.quran.feature.calendar.MonthView

/**
 * The calendar page (features C5 to C7): the month as a grid with the Hijri and the Gregorian days side by side, the day that is selected under it, the days that matter
 * that are coming, and the ways to the whole year of them and to the choices behind the dates. The day that is selected decides the month, so a change of the count moves the
 * month along with the day instead of leaving the reader in a month that no longer fits. Project_Manag/Docs/Calendar/screens.md.
 */
@Composable
fun CalendarScreen(control: CalendarControl, onOpenDays: () -> Unit, onOpenConvert: () -> Unit, onOpenSettings: () -> Unit, onBack: () -> Unit) {
    val now by rememberNowSeconds(control.clock)
    val today = remember(now) { control.todayAt(now) }
    // A prepared page may first be opened after midnight. Follow today until the reader selects a day.
    var selectedEpoch by rememberSaveable { mutableStateOf<Long?>(null) }
    val selected = selectedEpoch?.let { CalendarDay.fromEpochDay(it) } ?: today
    val settings = control.settings
    val view = remember(selected, settings) { CalendarView.monthOf(selected, settings) }
    val coming = remember(today, settings) { CalendarView.comingFrom(today, settings) }
    val select = { day: CalendarDay -> selectedEpoch = day.epochDay }

    // The choices behind the dates are the one thing the page lets the reader do besides reading it, so they are the symbol of the top bar, as on the prayer times page.
    PageScaffold(
        title = "Calendar",
        onBack = onBack,
        actions = { IconSymbolButton(LucideIcons.SlidersHorizontal, "Calendar settings", onOpenSettings, tint = QuranTheme.colors.text) },
    ) {
        when (view) {
            is MonthView.Unavailable -> UnavailableBlock(view.message, onToday = { select(today) }, onOpenSettings = onOpenSettings)
            is MonthView.Shown -> {
                MonthHeader(
                    grid = view.grid,
                    hasPrevious = view.hasPrevious,
                    hasNext = view.hasNext,
                    onPrevious = { select(CalendarView.dayAfterMoving(view, -1, today, settings)) },
                    onNext = { select(CalendarView.dayAfterMoving(view, 1, today, settings)) },
                )
                // A month gives way to the next with a short fade, and a tap on a day inside the month does not move anything: the target is the month, not the view of it.
                // The reader's own system setting for less motion takes the fade away (motionSpec).
                val fadeInSpec = motionSpec<Float>(Motion.STANDARD_MILLIS)
                val fadeOutSpec = motionSpec<Float>(Motion.QUICK_MILLIS)
                AnimatedContent(
                    targetState = view.grid.month,
                    transitionSpec = { fadeIn(fadeInSpec) togetherWith fadeOut(fadeOutSpec) },
                    label = "month",
                ) { month ->
                    val shown = if (month == view.grid.month) view else remember(month, settings) { CalendarView.show(month, settings) }
                    MonthGridView(shown.grid, shown.special, today, selected, settings.weekStart, select)
                }
                val cell = requireNotNull(view.grid.cellOf(selected)) { "The selected day $selected is not in the month it chose" }
                DayPanel(cell, view.special[selected].orEmpty(), settings, isToday = selected == today, onToday = if (selected == today) null else ({ select(today) }))
            }
        }
        // When the day is outside the count and today is too, the page has said why once: the coming days would only say it again.
        if (!(view is MonthView.Unavailable && coming is ComingView.Unavailable)) ComingDaysSection(coming, today, onPick = select)
        // The whole year is the end of the list of the coming days, so it is a link under it and not a row of its own.
        TextButton("All the days that matter", onOpenDays, atStart = true)
        HairlineDivider()
        MenuRow("Convert a date", "Gregorian to Hijri and back", onOpenConvert, icon = LucideIcons.ArrowLeftRight)
    }
}

// The count cannot answer for the day that is selected: the page says why in the count's own words, offers today and the choice of the count, and shows no month.
@Composable
private fun UnavailableBlock(message: String, onToday: () -> Unit, onOpenSettings: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        // An entry, not the size of the title of the page: at 28 sp the phrase broke and left "count" alone on a second line.
        QuranText("This day is outside the count", QuranTheme.typography.entry, modifier = Modifier.semantics { heading() })
        QuranText(message, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
        PrimaryButton("Back to today", onToday)
        TextButton("Change the way of counting", onOpenSettings, atStart = true)
    }
}
