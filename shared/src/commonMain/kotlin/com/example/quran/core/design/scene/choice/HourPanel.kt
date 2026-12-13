package com.example.quran.core.design.scene.choice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.selection.ChoiceChip
import com.example.quran.core.design.components.controls.seek.bar.SeekBar
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.time.TimeText
import com.example.quran.core.design.scene.time.DayNow
import com.example.quran.core.design.scene.time.MINUTES_PER_DAY

/**
 * The hour that is tried: [tried] is the minute of the wall clock of the place that is shown, or null for the hour it is now. Without a place ([day] is null) there are no prayer times, so there is
 * no hour to try.
 */
internal class HourTry(val day: DayNow?, val tried: Int?, val use24Hours: Boolean, val onTry: (Int?) -> Unit)

/**
 * Try the hour: a bar over the day of the place, a chip for each prayer and one for the hour it is now. What is tried changes the picture and nothing else: the home keeps its own hour. Without a
 * place there are no prayer times, so the panel says what brings the sun and the moon to the picture.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HourPanel(hour: HourTry) {
    val day = hour.day
    if (day == null) {
        Caption("Choose your place in the prayer times, and the sun and the moon follow your hour.")
        return
    }
    val minute = hour.tried ?: day.nowMinute
    fun clock(minuteOfDay: Int) = TimeText.clockText(minuteOfDay * SECONDS_PER_MINUTE, hour.use24Hours)
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.l), verticalAlignment = Alignment.CenterVertically) {
        QuranText(clock(minute), QuranTheme.typography.title, modifier = Modifier.weight(1f))
        ChoiceChip("Now", selected = hour.tried == null, onClick = { hour.onTry(null) })
    }
    SeekBar(minute, 0, MINUTES_PER_DAY - 1, onSeek = { hour.onTry(it) }, description = "Hour of the day", stateText = ::clock, modifier = Modifier.padding(horizontal = Spacing.l), onDrag = { if (it != null) hour.onTry(it) })
    // The six prayers wrap onto a second line where they do not fit: a row that slid sideways would hide the last of them (Isha) beyond the edge, with nothing to say that it goes on.
    FlowRow(Modifier.padding(horizontal = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        val times = day.times
        listOf("Fajr" to times.fajr, "Sunrise" to times.sunrise, "Dhuhr" to times.dhuhr, "Asr" to times.asr, "Maghrib" to times.maghrib, "Isha" to times.isha).forEach { (name, instant) ->
            val at = day.minuteOf(instant)
            ChoiceChip(name, selected = hour.tried == at, onClick = { hour.onTry(at) })
        }
    }
    Caption("Slide to see the picture at another hour. Only this view changes, your home stays on the hour it is.")
}

private const val SECONDS_PER_MINUTE = 60
