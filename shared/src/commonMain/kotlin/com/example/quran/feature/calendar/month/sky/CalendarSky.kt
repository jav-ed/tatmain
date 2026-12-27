package com.example.quran.feature.calendar.month.sky

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DateLead
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.calendar.DayCell
import com.example.quran.core.calendar.MonthNames
import com.example.quran.core.calendar.MoonPhase
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.language.words.CalendarPageText
import com.example.quran.core.time.CalendarDay
import com.example.quran.feature.calendar.CalendarWords
import com.example.quran.feature.calendar.month.ahead.DaysAhead
import com.example.quran.feature.calendar.month.ahead.DaysLeftFace
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/** The room of the bar with the back arrow that floats over the sky. */
internal val SKY_BAR = 56.dp

/**
 * The night sky at the top of the calendar, with two faces that a sideways swipe changes (owner, 2026-12-24): the selected day under its moon, and the days left until Ramadan and the two days
 * of Eid. The first face says the days until Ramadan too, so the most asked question never waits behind the swipe.
 */
@Composable
internal fun CalendarSky(cell: DayCell, today: CalendarDay, settings: CalendarSettings, modifier: Modifier = Modifier) {
    val days = remember(today, settings) { DaysAhead.from(today, settings) }
    val opening = remember(days) { DaysAhead.opening(days, today, settings) }
    var chosenId by rememberSaveable { mutableStateOf<String?>(null) }
    val pager = rememberPagerState { if (opening == null) 1 else 2 }
    val scope = rememberCoroutineScope()
    val reduced = LocalSystemReducesMotion.current
    val show: (Int) -> Unit = { face -> scope.launch { if (reduced) pager.scrollToPage(face) else pager.animateScrollToPage(face) } }
    // A day the reader selects in the month is shown on the first view: on the second one the tap would seem to do nothing.
    var shownDay by remember { mutableStateOf(cell.gregorian) }
    LaunchedEffect(cell.gregorian) {
        if (cell.gregorian == shownDay) return@LaunchedEffect
        shownDay = cell.gregorian
        if (reduced) pager.scrollToPage(0) else pager.animateScrollToPage(0)
    }
    NightSky(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            // Both faces are laid out from the start, so the sky has the height of the taller one and does not jump under the finger.
            HorizontalPager(pager, Modifier.faceSwipe(pager), userScrollEnabled = false, beyondViewportPageCount = 1, verticalAlignment = Alignment.CenterVertically) { face ->
                // The room of the bar belongs to the face and not to the pager, which cuts at its edge: the light of the moon reaches up behind the bar.
                Box(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).padding(top = SKY_BAR), contentAlignment = Alignment.Center) {
                    val room = Modifier.widthIn(max = Spacing.readingColumn).padding(horizontal = Spacing.pageSide)
                    if (face == 0) NightFace(
                        lines = DateLines.of(cell.gregorian, cell.hijri, settings.lead),
                        isToday = cell.gregorian == today,
                        arabicMonth = if (settings.lead == DateLead.Hijri) MonthNames.arabic(cell.hijri.month) else null,
                        countLine = CalendarWords.countLine(settings),
                        moonAge = nightOf(cell.gregorian),
                        // The light of the moon reaches past the edge of its view, so it goes out as the view leaves.
                        moonLight = { (1 - pager.getOffsetDistanceInPages(0).absoluteValue).coerceIn(0f, 1f) },
                        ahead = opening,
                        onOpenAhead = { show(1) },
                        modifier = room,
                    ) else if (opening != null) DaysLeftFace(days, days.firstOrNull { it.id == chosenId } ?: opening, nightOf(today), onChoose = { chosenId = it.id }, modifier = room)
                }
            }
            if (pager.pageCount > 1) Faces(pager.currentPage, pager.pageCount, onNext = { show((pager.currentPage + 1) % pager.pageCount) }) else Box(Modifier.size(Spacing.l))
        }
    }
}

// Where the reader is among the faces, and the other way between them for whoever does not swipe (a screen reader, a keyboard).
@Composable
private fun Faces(current: Int, count: Int, onNext: () -> Unit) {
    val description = if (current == 0) CalendarPageText.showDaysLeft else CalendarPageText.showDay
    Row(
        Modifier.height(Spacing.compactTarget).clip(ControlStyle.compact).clickable(role = Role.Button, onClick = onNext).semantics { contentDescription = description }.padding(horizontal = Spacing.xl),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { Box(Modifier.size(DOT).background(if (it == current) SkyInk.text else SkyInk.text.copy(alpha = .35f), CircleShape)) }
    }
}

/** The age of the moon in the night of a day. The night of a Hijri day comes before its daylight, so it is the midnight the Gregorian day begins with; in which time zone changes nothing to see. */
internal fun nightOf(day: CalendarDay): Double = MoonPhase.ageDays(day.startUtcSeconds)

private val DOT = 6.dp
