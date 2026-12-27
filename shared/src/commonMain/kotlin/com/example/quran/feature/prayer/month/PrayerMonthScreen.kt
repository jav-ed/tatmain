package com.example.quran.feature.prayer.month

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.calendar.DateLead
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerMonthText
import com.example.quran.core.language.words.PrayerReasonsText
import com.example.quran.core.language.words.PrayerTimesText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.schedule.MonthDay
import com.example.quran.core.prayer.schedule.MonthOutlook
import com.example.quran.core.prayer.PolarChoice
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.schedule.adjacentMonthStart
import com.example.quran.core.prayer.schedule.prayerMonthAround
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.dayAt
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.feature.prayer.PrayerControl
import com.example.quran.feature.prayer.PrayerWords
import com.example.quran.feature.prayer.times.CompactPrayerSetup

/**
 * The month of prayer times (feature Z8): every day of a month as one row, with the six times in columns and the two dates beside each other, the calendar the reader put first leading
 * (the Hijri month by default, 29 or 30 days; the Gregorian month where the reader chose it first). The name of the month with its arrows and the heads of the columns stay in place while
 * the days scroll, the month of today opens on today, and a month the reader moves to comes in from the side it lies on. Today is held in a soft wash with the next prayer in the
 * accent, Fridays are in the accent. It uses the same calculation as the page of today ([prayerMonthAround] asks the function that page asks), so the two never disagree. [onSwapLead]
 * puts the other calendar first, for the reader who wants it right here; the choice is the one of the calendar settings. Only the place is required.
 */
@Composable
fun PrayerMonthScreen(control: PrayerControl, onOpenPlace: () -> Unit, onOpenMethod: () -> Unit, onSwapLead: () -> Unit, onBack: () -> Unit) {
    val settings = control.settings
    val calendar = control.calendar
    val now by rememberNowSeconds(control.clock)
    // The month opens on the month of today at the place, or on the phone's own date while no place is chosen.
    val today = remember(now, settings.place) { control.clock.dayAt(settings.place?.zoneId ?: control.clock.deviceZoneId, now) }
    // The page keeps one day of the month it shows, not the month: the month is the one of that day in the calendar that leads, so putting the other calendar first keeps the reader where they are.
    var anchor by rememberSaveable(settings.place) { mutableLongStateOf(today.epochDay) }
    // Which way the reader moved last: 1 to a later month, -1 to an earlier one, 0 where the page opened or the calendars swapped. The month that arrives comes in from that side.
    var direction by remember { mutableIntStateOf(0) }
    val around = CalendarDay.fromEpochDay(anchor)
    val outlook = remember(settings, calendar, anchor) { prayerMonthAround(settings, control.clock, around, calendar) }
    // The prayer that comes next, for the cell of today that stands out. After Isha the next one is the Fajr of tomorrow, which is not in today's row.
    val next = remember(settings, calendar, now) {
        (prayerOutlook(settings, control.clock, now, calendar) as? PrayerOutlook.Ready)?.next?.takeIf { !it.tomorrow }?.prayer
    }

    fun moveTo(day: CalendarDay) {
        direction = day.epochDay.compareTo(anchor)
        anchor = day.epochDay
    }

    fun swapLead() {
        direction = 0
        onSwapLead()
    }

    val swapDescription = if (calendar.lead == DateLead.Hijri) PrayerMonthText.gregorianFirst else PrayerMonthText.hijriFirst
    val swap: @Composable RowScope.() -> Unit = { IconSymbolButton(LucideIcons.ArrowLeftRight, swapDescription, ::swapLead) }
    when (outlook) {
        is MonthOutlook.NotSet -> PageScaffold(title = PrayerTimesText.theMonth, onBack = onBack) {
            CompactPrayerSetup(settings, onOpenPlace, onOpenMethod)
        }
        // The count has no Hijri month here: the page says where the count ends and offers the way to today and the other calendar, and shows no table of guesses.
        is MonthOutlook.OutsideCount -> PageScaffold(title = PrayerTimesText.theMonth, onBack = onBack, actions = swap) {
            Column(Modifier.fillMaxWidth().padding(top = Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
                QuranText(PrayerMonthText.nothingHere, QuranTheme.typography.title, modifier = Modifier.semantics { heading() })
                QuranText(outlook.reason, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
                PrimaryButton(PrayerMonthText.goToToday, { moveTo(today) })
            }
        }
        is MonthOutlook.Ready -> {
            val previous = remember(anchor, calendar) { adjacentMonthStart(around, calendar, -1) }
            val following = remember(anchor, calendar) { adjacentMonthStart(around, calendar, 1) }
            val calm = LocalSystemReducesMotion.current
            // A new month gets a new slide that starts at its side and runs to rest, so its first frame is already out of sight and never shows the old month's place.
            val slide = remember(outlook.lead, outlook.year, outlook.month) { Animatable(if (calm) 0f else direction.toFloat()) }
            val spec = motionSpec<Float>(Motion.STANDARD_MILLIS)
            LaunchedEffect(slide) { slide.animateTo(0f, spec) }
            val inTodaysMonth = outlook.days.any { it.day == today }
            val noTimes = PrayerMonthWords.withoutTimes(outlook.days)
            val start = openingRow(outlook, today, leadingItems = if (noTimes.isEmpty()) 0 else 1)
            val list = rememberLazyListState(initialFirstVisibleItemIndex = start)
            OpenAtItsPlace(list, outlook, start)

            LazyPageScaffold(
                title = PrayerTimesText.theMonth,
                onBack = onBack,
                state = list,
                // The way back to the month of today, only where the reader has left it, and the swap of the calendars. The line ends in nothing else, so nothing moves when "Today" comes.
                actions = {
                    if (!inTodaysMonth) TextButton(SharedPagesText.today, { moveTo(today) })
                    swap()
                },
                above = {
                    MonthBar(outlook, slide, hasPrevious = previous != null, hasNext = following != null, onPrevious = { previous?.let(::moveTo) }, onNext = { following?.let(::moveTo) })
                    ColumnHead()
                },
                listTopPadding = 0.dp,
            ) {
                // Why some days have no times, and where the sun does not rise or set the way to the times of the 48th parallel, as on the page of the day (the table then names them as that).
                if (noTimes.isNotEmpty()) item(key = NO_TIMES_KEY) {
                    Column(Modifier.fillMaxWidth().padding(vertical = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        noTimes.forEach { QuranText(it, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary) }
                        if (settings.polar != PolarChoice.Parallel48 && outlook.days.any { it is MonthDay.NoTimes && it.sunDoesNotRiseOrSet }) {
                            PrimaryButton(PrayerReasonsText.useParallel, { control.change { it.copy(polar = PolarChoice.Parallel48) } })
                        }
                    }
                }
                itemsIndexed(outlook.days, key = { _, day -> day.day.epochDay }) { index, day ->
                    DayRow(day, outlook.lead, isToday = day.day == today, next, first = index == 0, use24Hours = settings.clock == ClockStyle.Hours24, slide)
                }
                item(key = NOTES_KEY) {
                    Column(Modifier.fillMaxWidth().padding(top = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        PrayerMonthWords.marks(outlook.days, outlook.method.displayName, settings.highLatitudeRule).forEach {
                            QuranText(it, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
                        }
                        if (settings.clock == ClockStyle.Hours12) QuranText(PrayerMonthText.twelveHours, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
                        QuranText(PrayerWords.methodLine(outlook.place.shownName, outlook.method.displayName), QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
                    }
                }
            }
        }
    }
}

// The row a month opens at: the month of today on today with two days over it, so the reader sees what came just before, and every other month on its first day. A month with days
// that have no times opens at the top, where the page says why and where the way to the 48th parallel is. [leadingItems] are the items of the list that come before the first day.
private fun openingRow(outlook: MonthOutlook.Ready, today: CalendarDay, leadingItems: Int): Int {
    val index = outlook.days.indexOfFirst { it.day == today }
    return if (leadingItems == 0 && index >= 0) (index - DAYS_BEFORE_TODAY).coerceAtLeast(0) else 0
}

/**
 * Brings the list to [start] when the month changes (or the calendar that leads does). The request is made as the new month is composed and before the frame is laid out, so the days
 * of the new month never show at the place the old one was scrolled to. The first month needs none: the list was made at its place.
 */
@Composable
private fun OpenAtItsPlace(list: LazyListState, outlook: MonthOutlook.Ready, start: Int) {
    val month = (if (outlook.lead == DateLead.Hijri) HIJRI_KEY else 0) + outlook.year * MONTHS_PER_YEAR + outlook.month
    val shown = remember { mutableIntStateOf(month) }
    SideEffect {
        if (shown.intValue != month) {
            shown.intValue = month
            list.requestScrollToItem(start)
        }
    }
}

private const val MONTHS_PER_YEAR = 12
private const val HIJRI_KEY = 1_000_000
private const val DAYS_BEFORE_TODAY = 2
private const val NO_TIMES_KEY = "no times"
private const val NOTES_KEY = "notes"
