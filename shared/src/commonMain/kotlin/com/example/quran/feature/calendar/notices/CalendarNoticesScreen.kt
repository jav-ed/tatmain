package com.example.quran.feature.calendar.notices

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.calendar.SpecialDays
import com.example.quran.core.calendar.notices.CalendarNoticeOutlook
import com.example.quran.core.calendar.notices.CalendarNoticeSettings
import com.example.quran.core.calendar.notices.calendarNoticePlan
import com.example.quran.core.design.components.text.ExplainedText
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.notifications.NoticeAnswer
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.feature.calendar.CalendarControl
import com.example.quran.feature.calendar.CalendarWords
import kotlinx.coroutines.launch

/** Only explicit choices enable a day; the dates and source notes keep their existing uncertainty. */
@Composable
fun CalendarNoticesScreen(calendar: CalendarControl, onOpenCalendarSettings: () -> Unit, onBack: () -> Unit) {
    val control = checkNotNull(calendar.notices) { "This platform has no calendar notice service" }
    val scheduler = control.scheduler
    val allowed by scheduler.allowed.collectAsState()
    val now by rememberNowSeconds(calendar.clock)
    val plan = remember(calendar.settings, control.settings, now) { calendarNoticePlan(calendar.settings, control.settings, calendar.clock, now) }
    val scope = rememberCoroutineScope()
    var answer by remember { mutableStateOf<NoticeAnswer?>(null) }
    var asking by remember { mutableStateOf(false) }
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    val prose = type.caption.copy(textDirection = TextDirection.ContentOrLtr)

    fun ask() {
        if (asking) return
        asking = true
        scope.launch {
            try { answer = scheduler.askNotices() } finally { asking = false }
        }
    }

    PageScaffold(title = "Calendar notices", onBack = onBack) {
        QuranText("A quiet reminder around noon on your phone, the day before each date you choose. Your phone may delay it; reminders more than six hours late are skipped.", prose, color = colors.textSecondary)
        ExplainedText(
            short = "Dates follow ${CalendarWords.countLine(calendar.settings)}. None are chosen for you.",
            long = "These are the days and notes of the existing calendar list. Communities can keep different dates. Where the source gives several dates, a reminder is offered before each one; a run of days has a reminder before each date too. The list is not a recommendation to observe a day.",
            textStyle = prose,
            shortColor = colors.textSecondary,
        )
        TextButton("Calendar settings", onOpenCalendarSettings, atStart = true)

        if (control.settings.enabledIds.isNotEmpty()) {
            PageSection("Notices") {
                if (!allowed) {
                    QuranText(when (answer) {
                        NoticeAnswer.Denied -> "You said no, so no calendar notice can appear. You can ask again."
                        NoticeAnswer.Blocked -> "Open the phone's settings and allow this app and its Calendar notices channel."
                        else -> "Your phone needs your permission to show calendar notices."
                    }, type.body.copy(textDirection = TextDirection.ContentOrLtr))
                    PrimaryButton(if (answer == NoticeAnswer.Blocked) "Open the phone's settings" else "Allow notices", {
                        if (answer == NoticeAnswer.Blocked) scheduler.openNoticeSettings() else ask()
                    })
                }
                when (plan) {
                    CalendarNoticeOutlook.Off -> Unit
                    CalendarNoticeOutlook.OutsideCount -> QuranText("No notices fit the dates this way of counting covers. Choose another count in Calendar settings.", prose, color = colors.textSecondary)
                    is CalendarNoticeOutlook.Planned -> {
                        val next = plan.notices.firstOrNull()
                        if (allowed) {
                            QuranText(if (next == null) "No further chosen dates in this planning window." else "Next reminder day: ${TimeText.shortDate(CalendarDay.fromEpochDay(next.day))}, around noon.", type.body.copy(textDirection = TextDirection.ContentOrLtr))
                            if (next != null) QuranText(next.text, prose, color = colors.textSecondary)
                            QuranText("Time zone: ${calendar.clock.deviceZoneId}. Planned through ${TimeText.shortDate(plan.through)} ${plan.through.year}. Opening the app refreshes the coming year.", prose, color = colors.textSecondary)
                            if (next != null) TextButton("Show a notice now", { scheduler.showSample(next) }, atStart = true)
                        } else QuranText("Your chosen dates stay saved while notices are blocked.", prose, color = colors.textSecondary)
                    }
                }
                TextButton("Turn all calendar notices off", { control.change { CalendarNoticeSettings() } }, atStart = true)
            }
        }
        PageSection("Choose days") {
            Column {
                SpecialDays.byId.entries.forEachIndexed { index, (id, day) ->
                    if (index > 0) HairlineDivider()
                    SwitchRow(day.name, id in control.settings.enabledIds, { enabled ->
                        control.change { it.with(id, enabled) }
                        if (enabled && !allowed) ask()
                    }, description = listOfNotNull(CalendarWords.hijriWhen(day), day.note).joinToString(". "))
                }
            }
        }
    }
}
