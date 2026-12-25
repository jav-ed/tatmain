package com.example.quran.entries.home.overview

import com.example.quran.core.language.words.HomeText
import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.PolarChoice
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.core.design.components.overview.OverviewHeader
import com.example.quran.feature.prayer.PrayerControl
import com.example.quran.feature.prayer.call.CallRow
import com.example.quran.feature.prayer.call.setup.CallPermissionNotice
import com.example.quran.feature.prayer.PrayerWords
import com.example.quran.feature.prayer.times.DayTimes
import com.example.quran.feature.prayer.times.NextPrayerHero
import com.example.quran.feature.prayer.times.CompactPrayerSetup
import com.example.quran.feature.prayer.times.MethodRow
import com.example.quran.feature.prayer.times.SunArc

/**
 * What the prayer times say, in short, over the home: the prayer that comes next, the arc of the day and the times. It is the same pieces as the prayer times page, so the two never
 * disagree, and it asks for the same choices in the same way where the page would ask (no place: choose a place and show the current method; a day without times: the words
 * and the way to the page). The rest of the page is one tap away, and so is the call to prayer, on a phone that can make one.
 */
@Composable
fun PrayerOverview(control: PrayerControl, onOpenPrayerTimes: () -> Unit, onOpenPlace: () -> Unit, onOpenMethod: () -> Unit, onOpenCall: () -> Unit) {
    val now by rememberNowSeconds(control.clock)
    val outlook = remember(control.settings, control.calendar, now) { prayerOutlook(control.settings, control.clock, now, control.calendar) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        when (outlook) {
            is PrayerOutlook.NotSet -> {
                OverviewHeader(SharedPagesText.prayerTimes, null)
                CompactPrayerSetup(control.settings, onOpenPlace, onOpenMethod)
            }
            is PrayerOutlook.Unavailable -> {
                val method = control.settings.method
                val words = PrayerWords.noTimes(outlook, method.displayName, parallelAlreadyChosen = control.settings.polar == PolarChoice.Parallel48)
                OverviewHeader(SharedPagesText.prayerTimes, outlook.place.title)
                QuranText(words.title, QuranTheme.typography.entry)
                QuranText(words.body, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
                TextButton(HomeText.openPrayerTimes, onOpenPrayerTimes, atStart = true)
            }
            is PrayerOutlook.Ready -> {
                val use24Hours = control.settings.clock == ClockStyle.Hours24
                OverviewHeader(SharedPagesText.prayerTimes, outlook.place.title)
                NextPrayerHero(outlook, use24Hours)
                CallPermissionNotice(control.call, onOpenCall)
                SunArc(outlook)
                MethodRow(outlook.method, onOpenMethod)
                DayTimes(outlook, use24Hours)
                // The call stands under the times it calls to, as on the page: it is the first thing a reader wants to do with them after reading them.
                control.call?.let { call ->
                    HairlineDivider()
                    CallRow(call, onOpenCall)
                }
                HairlineDivider()
                MenuRow(HomeText.allPrayerTimes, HomeText.allPrayerTimesLine, onOpenPrayerTimes)
            }
        }
    }
}
