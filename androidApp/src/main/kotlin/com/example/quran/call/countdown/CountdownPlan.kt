package com.example.quran.call.countdown

import com.example.quran.core.language.words.PrayerCallCountdownText
import com.example.quran.core.prayer.model.PrayerNames
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallOutlook
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.call.PlannedCall
import com.example.quran.core.prayer.call.callPlan
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.ZonedClock
import com.example.quran.core.time.dayAt
import com.example.quran.core.time.secondOfDayAt

internal enum class CountdownStyle(private val titleWords: () -> String, val tint: Int) {
    Progress({ PrayerCallCountdownText.progress }, 0xff95bff5.toInt()),
    Timer({ PrayerCallCountdownText.timer }, 0xff78d8ba.toInt()),
    PrayerTime({ PrayerCallCountdownText.prayerTime }, 0xfff1c47c.toInt());

    val title: String get() = titleWords()
}

internal data class CountdownChoices(
    val enabled: Boolean = false,
    val style: CountdownStyle = CountdownStyle.Progress,
    val minutes: Int = 15,
    val prayers: Set<Prayer> = CallSettings.CALLED.toSet(),
) {
    init {
        require(minutes in windows) { "Invalid live countdown length $minutes minutes. Expected one of $windows" }
        require(prayers.all { it in CallSettings.CALLED }) { "Invalid live countdown prayers $prayers" }
    }

    companion object {
        val windows = listOf(5, 10, 15, 30)
    }
}

internal data class PrayerWindow(
    val id: String, val name: String, val time: String, val following: String?,
    val end: Long, val duration: Int, val startLabel: String,
) {
    val start get() = end - duration
    fun active(now: Long) = now in start until end
    fun nextUpdate(now: Long, style: CountdownStyle): Long {
        if (now < start) return start
        require(active(now)) { "Expired prayer countdown $id at $now, ended at $end" }
        // Android ticks the seconds. Only the progress drawing needs minute changes.
        return if (style == CountdownStyle.Progress) minOf(end, start + ((now - start) / 60 + 1) * 60) else end
    }
}

// Read the same calculated days, including adjustments and Friday, without changing any calls or reminders.
private val allTimes = CallSettings(kinds = CallSettings.CALLED.associateWith { CallKind.Notice })

internal fun nextWindow(settings: PrayerSettings, clock: ZonedClock, now: Long, choices: CountdownChoices,
                        dismissed: String? = null): PrayerWindow? {
    val plan = callPlan(settings, allTimes, clock, now) as? CallOutlook.Planned ?: return null
    val index = plan.calls.indexOfFirst { it.prayer in choices.prayers && it.id != dismissed }
    if (index < 0) return null
    fun PlannedCall.name() = PrayerNames.title(prayer, friday)
    fun PlannedCall.time() = TimeText.clockText(secondOfDay, settings.clock == ClockStyle.Hours24)
    val next = plan.calls[index]
    val following = plan.calls.getOrNull(index + 1)?.let { PrayerCallCountdownText.nameAt(it.name(), it.time()) }
    val duration = choices.minutes * 60
    val start = next.utcSeconds - duration
    val zone = checkNotNull(settings.place).zoneId
    val day = clock.dayAt(zone, start)
    val today = clock.dayAt(zone, now)
    val startTime = TimeText.clockText(clock.secondOfDayAt(zone, start), settings.clock == ClockStyle.Hours24)
    val startLabel = when (day) {
        today -> PrayerCallCountdownText.startsAt(startTime)
        today.plusDays(1) -> PrayerCallCountdownText.startsTomorrow(startTime)
        else -> PrayerCallCountdownText.startsOn(TimeText.shortDate(day), startTime)
    }
    return PrayerWindow(next.id, next.name(), next.time(), following, next.utcSeconds, duration, startLabel)
}
