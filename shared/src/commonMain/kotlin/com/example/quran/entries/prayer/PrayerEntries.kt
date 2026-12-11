package com.example.quran.entries.prayer

import androidx.compose.runtime.State
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.entries.ScreenWiring
import com.example.quran.navigation.AdhanLookPage
import com.example.quran.navigation.AdhanPage
import com.example.quran.navigation.CalendarPage
import com.example.quran.navigation.CalendarSettingsPage
import com.example.quran.navigation.CalendarNoticesPage
import com.example.quran.feature.calendar.notices.CalendarNoticesScreen
import com.example.quran.navigation.ConvertPage
import com.example.quran.navigation.PrayerCallPage
import com.example.quran.navigation.PrayerMonthPage
import com.example.quran.navigation.PrayerMethodPage
import com.example.quran.navigation.PrayerPlacePage
import com.example.quran.navigation.PrayerSettingsPage
import com.example.quran.navigation.PrayerTimesPage
import com.example.quran.navigation.SpecialDaysPage
import com.example.quran.feature.calendar.month.CalendarScreen
import com.example.quran.feature.calendar.CalendarSettingsScreen
import com.example.quran.feature.calendar.convert.ConvertScreen
import com.example.quran.feature.calendar.SpecialDaysScreen
import com.example.quran.feature.prayer.call.CallScreen
import com.example.quran.feature.prayer.settings.PrayerMethodScreen
import com.example.quran.feature.prayer.month.PrayerMonthScreen
import com.example.quran.feature.prayer.place.PrayerPlaceScreen
import com.example.quran.feature.prayer.settings.PrayerSettingsScreen
import com.example.quran.feature.prayer.times.PrayerTimesScreen
import com.example.quran.core.design.scene.window.SceneView
import com.example.quran.core.scene.FINISHED_LOOKS
import com.example.quran.entries.home.rememberHomeMoment

/** The prayer times and the calendar with the pages of their choices. */
internal fun EntryProviderScope<NavKey>.prayerAndCalendarEntries(wiring: State<ScreenWiring>) {
    entry<PrayerTimesPage> {
        with(wiring.value) {
            // The window is the home's own picture at this hour; a picture of the theme's paper has no sky, and the calm dunes stand in then.
            val moment = rememberHomeMoment(prayer, calendar)
            val window = SceneView.of(home.settings.scene, moment.sky)
                ?: checkNotNull(SceneView.of(FINISHED_LOOKS.first().scene, moment.sky)) { "The calm dunes have a sky, so a window can always be drawn on them" }
            PrayerTimesScreen(prayer, window, onOpenSettings = { open(PrayerSettingsPage) }, onOpenPlace = { open(PrayerSettingsPage); open(PrayerPlacePage) }, onOpenMethod = { open(PrayerSettingsPage); open(PrayerMethodPage) }, onOpenCalendar = { open(CalendarPage) }, onOpenMonth = { open(PrayerMonthPage) }, onOpenCall = { open(PrayerCallPage) }, onBack = { back() })
        }
    }
    entry<PrayerSettingsPage> {
        with(wiring.value) {
            PrayerSettingsScreen(prayer, onOpenPlace = { open(PrayerPlacePage) }, onOpenMethod = { open(PrayerMethodPage) }, onBack = { back() })
        }
    }
    entry<PrayerPlacePage> {
        with(wiring.value) {
            PrayerPlaceScreen(prayer, onBack = { back() })
        }
    }
    entry<PrayerMethodPage> {
        with(wiring.value) {
            PrayerMethodScreen(prayer, onBack = { back() })
        }
    }
    entry<PrayerCallPage> {
        with(wiring.value) {
            // The row that opens this page is only drawn where the phone can make a call, so a page opened without one is a mistake in the caller and stops with a message.
            val call = requireNotNull(prayer.call) { "The call to prayer page was opened on a device that cannot make a call to prayer" }
            CallScreen(prayer, call, onOpenMethodAndPlace = { open(PrayerSettingsPage) }, onOpenAdhanLook = { open(AdhanLookPage) }, onBack = { back() })
        }
    }
    entry<AdhanPage> { page ->
        with(wiring.value) {
            AdhanEntry(Prayer.valueOf(page.prayer), this, onClose = { back() })
        }
    }
    entry<AdhanLookPage> {
        with(wiring.value) {
            AdhanLookEntry(this, onBack = { back() })
        }
    }
    entry<PrayerMonthPage> {
        with(wiring.value) {
            PrayerMonthScreen(prayer, onOpenPlace = { open(PrayerSettingsPage); open(PrayerPlacePage) }, onOpenMethod = { open(PrayerSettingsPage); open(PrayerMethodPage) }, onSwapLead = { calendar.change { it.copy(lead = it.lead.other) } }, onBack = { back() })
        }
    }
    entry<CalendarPage> {
        with(wiring.value) {
            CalendarScreen(calendar, onOpenDays = { open(SpecialDaysPage) }, onOpenConvert = { open(ConvertPage) }, onOpenSettings = { open(CalendarSettingsPage) }, onBack = { back() })
        }
    }
    entry<SpecialDaysPage> {
        with(wiring.value) {
            SpecialDaysScreen(calendar, onOpenSettings = { open(CalendarSettingsPage) }, onBack = { back() })
        }
    }
    entry<ConvertPage> {
        with(wiring.value) {
            ConvertScreen(calendar, onOpenSettings = { open(CalendarSettingsPage) }, onBack = { back() })
        }
    }
    entry<CalendarSettingsPage> {
        with(wiring.value) {
            CalendarSettingsScreen(calendar, onBack = { back() }, onOpenNotices = calendar.notices?.let { { open(CalendarNoticesPage) } })
        }
    }
    entry<CalendarNoticesPage> {
        with(wiring.value) {
            CalendarNoticesScreen(calendar, onOpenCalendarSettings = { open(CalendarSettingsPage) }, onBack = { back() })
        }
    }
}
