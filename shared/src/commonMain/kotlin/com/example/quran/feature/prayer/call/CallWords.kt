package com.example.quran.feature.prayer.call

import com.example.quran.core.prayer.model.PrayerNames
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.call.CallMoment
import com.example.quran.core.prayer.call.CallNotice
import com.example.quran.core.prayer.call.PlannedCall
import com.example.quran.core.time.TimeText

/**
 * What the notices of the call to prayer say. Short and plain, because a notice is read at a glance: the prayer by its name (Jumu'ah on a Friday for Dhuhr), the time on the
 * wall of the place and the place. A reminder says how long it is until the prayer. They name times of the day and carry no text of the Quran.
 */
object CallWords {
    fun title(call: PlannedCall): String {
        val name = PrayerNames.title(call.prayer, call.friday)
        return if (call.moment == CallMoment.AtPrayer) name else PrayerCallPageText.inMinutes(call.minutesBefore, name)
    }

    fun text(call: PlannedCall, clock: ClockStyle): String = "${TimeText.clockText(call.secondOfDay, clock == ClockStyle.Hours24)} · ${call.placeName}"

    fun notice(call: PlannedCall, clock: ClockStyle) = CallNotice(call.id, call.utcSeconds, title(call), text(call, clock), reminder = call.moment == CallMoment.Reminder, voiceId = call.voiceId, volume = call.volume, prayer = call.prayer)
}
