package com.example.quran.feature.prayer.call

import com.example.quran.core.prayer.model.PrayerNames
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.prayer.call.CallMoment
import com.example.quran.core.prayer.call.CallOutlook
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.ZonedClock
import com.example.quran.core.time.dayAt
import com.example.quran.core.time.secondOfDayAt

internal data class ReminderPreview(
    val minutes: Int,
    val reminder: String,
    val prayer: String,
    val prayerTime: String,
)

// A prayer can still be ahead when its reminder has passed. Use the planner's next reminder directly.
internal fun CallOutlook.reminderPreview(clock: ZonedClock, zoneId: String?, now: Long, use24: Boolean): ReminderPreview? {
    val next = (this as? CallOutlook.Planned)?.calls?.firstOrNull { it.moment == CallMoment.Reminder } ?: return null
    val zone = checkNotNull(zoneId) { "A planned reminder for ${next.prayer} at ${next.utcSeconds} requires the prayer place's time zone" }
    val today = clock.dayAt(zone, now)
    fun time(instant: Long): String {
        // The two instants can fall on different dates or on opposite sides of a clock change.
        val wallTime = TimeText.clockText(clock.secondOfDayAt(zone, instant), use24)
        return when (val day = clock.dayAt(zone, instant)) {
            today -> wallTime
            today.plusDays(1) -> PrayerCallPageText.tomorrowAt(wallTime)
            else -> "${TimeText.shortDate(day)} $wallTime"
        }
    }
    return ReminderPreview(next.minutesBefore, time(next.utcSeconds), PrayerNames.title(next.prayer, next.friday), time(next.prayerUtcSeconds))
}

@Composable
internal fun ReminderTimeline(preview: ReminderPreview, allowed: Boolean) {
    val label = if (allowed) PrayerCallPageText.nextReminder else PrayerCallPageText.preview
    val end = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextAlign.Left else TextAlign.Right
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    Column(Modifier.fillMaxWidth().clearAndSetSemantics {
        contentDescription = PrayerCallPageText.previewSpoken(label, preview.reminder, preview.minutes, preview.prayer, preview.prayerTime)
    }) {
        if (isLargeText()) {
            ReminderLine(label, preview.reminder, highlighted = true)
            LeadTime(preview.minutes)
            ReminderLine(preview.prayer, preview.prayerTime, highlighted = false)
            return@Column
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            QuranText(label, type.caption, Modifier.weight(1f), colors.textSecondary)
            QuranText(preview.prayer, type.caption, Modifier.weight(1f), colors.textSecondary, textAlign = end)
        }
        LeadTime(preview.minutes)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            QuranText(preview.reminder, type.entry, Modifier.weight(1f), colors.ornamentText)
            QuranText(preview.prayerTime, type.entry, Modifier.weight(1f), textAlign = end)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderLine(label: String, time: String, highlighted: Boolean) {
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        QuranText(label, type.caption, Modifier.alignByBaseline().padding(end = Spacing.s), colors.textSecondary)
        QuranText(time, type.body, Modifier.alignByBaseline(), if (highlighted) colors.ornamentText else colors.text)
    }
}

@Composable
private fun LeadTime(value: Int) {
    val colors = QuranTheme.colors
    val minutes by animateFloatAsState(value.toFloat(), motionSpec(Motion.FOLLOW_MILLIS))
    val ticks = CallSettings.REMINDER_CHOICES.max() / TICK_MINUTES + 1
    Canvas(Modifier.fillMaxWidth().height(Spacing.xxl)) {
        val inset = 6.dp.toPx()
        val ink = colors.ornament
        fun position(fromPrayer: Float): Offset {
            val x = inset + (size.width - 2 * inset) * (fromPrayer / ticks)
            return Offset(if (layoutDirection == LayoutDirection.Rtl) x else size.width - x, center.y)
        }
        val lead = minutes / TICK_MINUTES
        val marker = position(lead)
        val prayer = position(0f)
        drawLine(colors.divider, position(ticks.toFloat()), prayer, 1.5.dp.toPx())
        drawLine(ink, marker, prayer, 1.5.dp.toPx())
        for (tick in 1..ticks) {
            drawCircle(if (tick <= lead) ink else colors.divider, 2.dp.toPx(), position(tick.toFloat()))
        }
        drawCircle(ink.copy(alpha = .2f), 11.dp.toPx(), marker)
        drawCircle(ink, 5.dp.toPx(), marker)
        drawCircle(ink, 4.dp.toPx(), prayer)
    }
}

private const val TICK_MINUTES = 5
