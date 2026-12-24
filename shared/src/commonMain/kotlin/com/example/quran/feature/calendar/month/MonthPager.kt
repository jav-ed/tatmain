package com.example.quran.feature.calendar.month

import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.lerp
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.HijriMonth
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.time.CalendarDay
import com.example.quran.feature.calendar.CalendarView
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlin.math.absoluteValue
import kotlin.math.sign

/**
 * The months of the count side by side, the one of the selected day in front. The selected day owns the month: a choice elsewhere (a name, a day that is coming, today) moves the pages to it,
 * and a finger that turns a page tells [onMonth] once the page stands. The height follows the weeks of the two months under the finger, so what is under the grid never jumps.
 */
@Composable
internal fun MonthPager(month: HijriMonth, today: CalendarDay, selected: CalendarDay, settings: CalendarSettings, onMonth: (HijriMonth) -> Unit, onSelect: (CalendarDay) -> Unit) {
    // Another count has other months, so its pages start anew.
    key(settings.count) {
        val pager = rememberPagerState(pageOf(month, settings.count)) { pagesOf(settings.count) }
        FollowMonth(pager, month, settings.count, onMonth)
        val rowHeight = dayRowHeight(settings.dayMoons)
        val weeks = remember(settings) { mutableMapOf<Int, Int>() }
        fun heightOf(page: Int): Dp = rowHeight * weeks.getOrPut(page) { CalendarView.show(monthOf(page.coerceIn(0, pager.pageCount - 1), settings.count), settings).grid.weeks.size }
        HorizontalPager(
            pager, verticalAlignment = Alignment.Top, key = { it },
            // The next month waits just outside the page, so it comes in from the edge of the glass and not out of the margin.
            contentPadding = PaddingValues(horizontal = Spacing.pageSide), pageSpacing = Spacing.pageSide,
            modifier = Modifier.layout { measurable, constraints ->
                val turned = pager.currentPageOffsetFraction
                val height = lerp(heightOf(pager.currentPage), heightOf(pager.currentPage + turned.sign.toInt()), turned.absoluteValue).roundToPx()
                val grid = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                layout(grid.width, height) { grid.place(0, 0) }
            },
        ) { page ->
            val shown = remember(page, settings) { CalendarView.show(monthOf(page, settings.count), settings) }
            MonthGridView(shown.grid, shown.special, today, selected, settings.dayMoons, onSelect)
        }
    }
}

@Composable
private fun FollowMonth(pager: PagerState, month: HijriMonth, count: HijriCount, onMonth: (HijriMonth) -> Unit) {
    val reduced = LocalSystemReducesMotion.current
    val tell by rememberUpdatedState(onMonth)
    // Only a page turned by the finger speaks: the pages that pass while the calendar travels to a far month are not a choice.
    var byFinger by remember { mutableStateOf(false) }
    val target = pageOf(month, count)
    LaunchedEffect(target) {
        if (pager.currentPage == target && !pager.isScrollInProgress) return@LaunchedEffect
        byFinger = false
        if (reduced) pager.scrollToPage(target) else pager.animateScrollToPage(target)
    }
    LaunchedEffect(pager) {
        pager.interactionSource.interactions.filterIsInstance<DragInteraction>().collectLatest { drag ->
            if (drag is DragInteraction.Start) { byFinger = true; return@collectLatest }
            snapshotFlow { pager.isScrollInProgress }.first { !it }
            if (byFinger) tell(monthOf(pager.currentPage, count))
        }
    }
}

private const val MONTHS = 12

private fun pagesOf(count: HijriCount): Int = (HijriConverter.lastYear(count) - HijriConverter.firstYear(count) + 1) * MONTHS

private fun pageOf(month: HijriMonth, count: HijriCount): Int = (month.year - HijriConverter.firstYear(count)) * MONTHS + month.month - 1

private fun monthOf(page: Int, count: HijriCount): HijriMonth = HijriMonth(HijriConverter.firstYear(count) + page / MONTHS, page % MONTHS + 1)
