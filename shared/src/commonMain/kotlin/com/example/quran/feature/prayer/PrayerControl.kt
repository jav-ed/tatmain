package com.example.quran.feature.prayer

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.place.PlaceLocator
import com.example.quran.core.time.ZonedClock
import com.example.quran.feature.prayer.call.CallControl
import com.example.quran.feature.prayer.place.SavedPlacesControl

/**
 * What the prayer pages need from the app, in one object: the reader's choices as they are now, the way to change them (the app keeps and saves them) and the clock of
 * the phone, and the reading of the phone's place where the device has one. The pages never read the time or the zone from anywhere else, so a test or a tool can hand in a
 * clock of its own. [locator] is null on a device that cannot tell where it is, and the place page then has no "Use my place". [calendar] is the reader's way of counting the Hijri date,
 * which the date under the place follows. [call] is the phone's way of making the call to prayer, null where it cannot (the desktop), and the prayer pages then offer no call.
 */
class PrayerControl(
    val settings: PrayerSettings,
    val change: ((PrayerSettings) -> PrayerSettings) -> Unit,
    val clock: ZonedClock,
    val savedPlaces: SavedPlacesControl,
    val locator: PlaceLocator? = null,
    val calendar: CalendarSettings = CalendarSettings(),
    val call: CallControl? = null,
)
