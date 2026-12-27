package com.example.quran.core.design.scene.choice

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.design.layout.isLargeText
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.seek.bar.SeekBar
import com.example.quran.core.design.components.controls.selection.ActionChip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.scene.time.DayNow
import com.example.quran.core.design.scene.time.MINUTES_PER_DAY
import com.example.quran.core.design.scene.time.SAMPLE_SUNSET
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.LookScenesText
import com.example.quran.core.language.words.PrayerNamesText
import com.example.quran.core.time.TimeText

/** Null resets both views to the actual sky, including the painted sunset before a place is chosen. */
internal class HourTry(val day: DayNow?, val tried: Int?, val use24Hours: Boolean, val onTry: (Int?) -> Unit)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PreviewClock(hour: HourTry) {
    val minute = hour.tried ?: hour.day?.nowMinute ?: SAMPLE_SUNSET
    fun clock(at: Int) = TimeText.clockText(at * SECONDS_PER_MINUTE, hour.use24Hours)
    val label = if (hour.day == null) LookScenesText.sampleTime else LookScenesText.previewTime
    val inset = Modifier.fillMaxWidth().padding(horizontal = Spacing.l)
    if (isLargeText()) {
        QuranText(label, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, modifier = inset)
        FlowRow(inset, horizontalArrangement = Arrangement.SpaceBetween) {
            QuranText(clock(minute), QuranTheme.typography.title)
            ActionChip(if (hour.day == null) LookScenesText.reset else LookScenesText.now, onClick = { hour.onTry(null) })
        }
    } else {
        Row(inset, verticalAlignment = Alignment.CenterVertically) {
            QuranText(label, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, modifier = Modifier.weight(1f))
            QuranText(clock(minute), QuranTheme.typography.title, modifier = Modifier.padding(end = Spacing.m))
            ActionChip(if (hour.day == null) LookScenesText.reset else LookScenesText.now, onClick = { hour.onTry(null) })
        }
    }
    // The time ruler measures physical x from the left. Keep thumb, fill and input on the same axis.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        SeekBar({ minute }, 0, MINUTES_PER_DAY - 1, onSeek = { hour.onTry(it) }, description = LookScenesText.previewTime,
            stateText = ::clock, modifier = Modifier.padding(horizontal = Spacing.l).height(Spacing.touchTarget),
            onDrag = { if (it != null) hour.onTry(it) })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HourPanel(hour: HourTry) {
    PreviewClock(hour)
    val day = hour.day ?: return
    // The six prayers wrap onto a second line where they do not fit: a row that slid sideways would hide the last of them (Isha) beyond the edge, with nothing to say that it goes on.
    PreviewTimes {
        val times = day.times
        listOf(PrayerNamesText.fajr to times.fajr, PrayerNamesText.sunrise to times.sunrise, PrayerNamesText.dhuhr to times.dhuhr, PrayerNamesText.asr to times.asr, PrayerNamesText.maghrib to times.maghrib, PrayerNamesText.isha to times.isha).forEach { (name, instant) ->
            val at = day.minuteOf(instant)
            PreviewTime(name, hour.tried == at) { hour.onTry(at) }
        }
    }
}

/** Quiet shortcuts below Light. Let the names wrap together instead of clipping the last prayer. */
@Composable
internal fun PreviewTimes(content: @Composable () -> Unit) {
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = Spacing.s).selectableGroup(),
        horizontalArrangement = Arrangement.SpaceEvenly) { content() }
}

@Composable
internal fun PreviewTime(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    Box(Modifier.clip(ControlStyle.compact).background(if (selected) colors.highlight else Color.Transparent)
        .selectable(selected, role = Role.RadioButton, onClick = onClick)
        .sizeIn(minHeight = Spacing.touchTarget, minWidth = Spacing.touchTarget).padding(horizontal = Spacing.xs),
        contentAlignment = Alignment.Center) {
        QuranText(label, QuranTheme.typography.caption, color = if (selected) colors.ornamentText else colors.text)
    }
}

private const val SECONDS_PER_MINUTE = 60
