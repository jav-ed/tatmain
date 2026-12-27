package com.example.quran.call.timetable

import com.example.quran.core.language.words.LookScenesText
import com.example.quran.core.language.words.PrayerCallTimetableText
import com.example.quran.core.language.words.SettingsChoicesText
import com.example.quran.feature.prayer.widget.PrayerWidgetState
import com.example.quran.feature.prayer.widget.WidgetNextPrayer
import com.example.quran.feature.prayer.widget.WidgetTime

internal val TIMETABLE_TITLE: String get() = PrayerCallTimetableText.notice

internal enum class TimetableDesign(private val titleWords: () -> String) {
    AllSix({ PrayerCallTimetableText.allSix }), Pair({ PrayerCallTimetableText.nowAndNext }), Horizon({ SettingsChoicesText.horizon });

    val title: String get() = titleWords()
}

internal enum class Visibility(private val titleWords: () -> String) {
    Always({ PrayerCallTimetableText.always }), Alternate({ PrayerCallTimetableText.oneAtATime });

    val title: String get() = titleWords()
}

internal enum class Highlight(private val titleWords: () -> String) {
    Current({ PrayerCallTimetableText.current }), Next({ PrayerCallTimetableText.nextPrayer });

    val title: String get() = titleWords()
}

internal data class TimetableChoices(
    val enabled: Boolean = false,
    val design: TimetableDesign = TimetableDesign.AllSix,
    val visibility: Visibility = Visibility.Always,
    val highlight: Highlight = Highlight.Current,
) {
    inline fun visible(otherActive: () -> Boolean) = enabled && (visibility == Visibility.Always || !otherActive())
}

internal data class Moment(val name: String, val clock: String, val index: Int?, val label: String)

/** The widget includes sunrise as a time. It ends Fajr but never becomes a prayer. */
internal data class TimetablePlan(
    val choices: TimetableChoices,
    val times: List<WidgetTime>,
    val date: String,
    val following: WidgetNextPrayer,
    val redrawAtUtcSeconds: Long,
) {
    constructor(day: PrayerWidgetState.Ready, choices: TimetableChoices) :
        this(choices, day.times, day.date.lead, day.next, day.redrawAtUtcSeconds)

    init {
        require(times.size == 6) { "Prayer timetable needs six ordered times including sunrise, got ${times.size}" }
    }

    private fun moment(index: Int, label: String) = Moment(times[index].name, times[index].clock, index, label)
    private val last = times.indexOfLast(WidgetTime::passed)
    val current get() = last.takeIf { it >= 0 && it != SUNRISE }?.let { moment(it, LookScenesText.now) }
    val next get() = times.indices.firstOrNull { it != SUNRISE && !times[it].passed }?.let { moment(it, PrayerCallTimetableText.next) }
        ?: Moment(following.name, following.clock, null, PrayerCallTimetableText.tomorrow)
    val first = current ?: next
    val second = if (current != null) next else moment(SUNRISE, "")
    val selected = if (choices.highlight == Highlight.Next) next else current
    val showTomorrow = selected == next && next.index == null
    val summary = listOfNotNull(current, next).joinToString(" · ") { "${it.label} ${it.name} ${it.clock}" }
    val spoken = times.mapIndexed { i, t ->
        listOfNotNull(t.name, t.clock, selected?.takeIf { it.index == i }?.label).joinToString(" ")
    }.joinToString(", ") + if (next.index == null) ", $summary" else ""

    companion object {
        const val SUNRISE = 1
    }
}
