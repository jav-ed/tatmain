package com.example.quran.feature.prayer

import com.example.quran.core.model.Glance
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.time.TimeText

/**
 * What the prayer times say on their line of the main menu at the moment [nowUtcSeconds]: the prayer that comes next with the time left, and its time as the figure.
 * Where the page itself would ask or explain (no place chosen, a day without times), the line says so in a few words and shows no figure: it never shows a time the page cannot calculate.
 */
fun prayerGlance(control: PrayerControl, nowUtcSeconds: Long): Glance =
    when (val outlook = prayerOutlook(control.settings, control.clock, nowUtcSeconds, control.calendar)) {
        is PrayerOutlook.NotSet -> Glance(caption = PrayerWords.ask(outlook.needsPlace, outlook.needsMethod).button)
        is PrayerOutlook.Unavailable -> Glance(caption = "No times at this place today")
        is PrayerOutlook.Ready -> {
            val next = outlook.next
            if (next == null) {
                Glance(caption = "The next prayer is not known")
            } else {
                Glance(
                    caption = "${PrayerWords.nextHeading(next.prayer, next.tomorrow, outlook.friday)} ${TimeText.timeLeftText(next.secondsLeft)}",
                    figure = TimeText.clockText(next.secondOfDay, use24Hours = control.settings.clock == ClockStyle.Hours24),
                )
            }
        }
    }
