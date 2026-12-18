package com.example.quran.feature.prayer.call

import com.example.quran.core.dua.ours.Drafts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.call.CallOutlook
import com.example.quran.core.prayer.call.CallScheduler
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.call.callPlan
import com.example.quran.core.time.ZonedClock

/**
 * What the page of the call to prayer needs: the reader's choices as they are now, the way to change them (the app keeps and saves them) and the phone's own way of setting
 * notices. There is none on a device that cannot (the desktop), and the prayer pages then offer no call.
 */
class CallControl(val settings: CallSettings, val change: ((CallSettings) -> CallSettings) -> Unit, val scheduler: CallScheduler,
    val downloads: com.example.quran.core.download.install.DownloadCenter? = null, val audio: com.example.quran.core.prayer.adhan.AdhanPlayer? = null,
    val drafts: Drafts = Drafts.Refused, val look: com.example.quran.core.prayer.adhan.look.AdhanLook = com.example.quran.core.prayer.adhan.look.AdhanLook(),
    val home: com.example.quran.core.home.HomeSettings = com.example.quran.core.home.HomeSettings(),
    // The way to change the adhan's look from a player (its background), or null where the look is only shown.
    val changeLook: (((com.example.quran.core.prayer.adhan.look.AdhanLook) -> com.example.quran.core.prayer.adhan.look.AdhanLook) -> Unit)? = null)

/**
 * Keeps the notices that are set on the phone equal to the plan of the reader's choices: the next seven days, made again whenever the place, the method, an adjustment, the calls
 * or what the phone allows change, and whenever the app is opened (this runs again with the activity). With a call on and the phone not allowing it nothing is set, and the page of
 * the call says what is missing; the app never sets an inexact alarm instead. With nothing on, or without a place, every call that was set is taken away.
 */
@Composable
fun KeepCallsSet(prayer: PrayerSettings, calls: CallSettings, scheduler: CallScheduler, clock: ZonedClock, availableVoices: Set<String> = emptySet()) {
    val permissions by scheduler.permissions.collectAsState()
    // Library preferences and future defaults do not change any scheduled call.
    LaunchedEffect(prayer, calls.kinds, calls.voiceIds, calls.reminderMinutes, calls.volume, permissions, clock, availableVoices) {
        if (calls.voiceIds.isNotEmpty()) {
            val catalogue = com.example.quran.core.prayer.adhan.AdhanVoices
            catalogue.requireChoices(calls, catalogue.load())
        }
        when (val outlook = callPlan(prayer, calls, clock)) {
            is CallOutlook.Planned -> scheduler.replace(if (permissions.all) outlook.calls.filter { it.voiceId == null || (permissions.adhanAllowed && it.voiceId in availableVoices) }.map { CallWords.notice(it, prayer.clock) } else emptyList())
            is CallOutlook.NothingOn, is CallOutlook.NotSet -> scheduler.replace(emptyList())
        }
    }
}
