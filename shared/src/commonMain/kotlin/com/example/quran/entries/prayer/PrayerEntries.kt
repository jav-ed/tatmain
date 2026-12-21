package com.example.quran.entries.prayer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.entries.ScreenWiring
import com.example.quran.navigation.AdhanLookPage
import com.example.quran.navigation.AdhanPage
import com.example.quran.navigation.AdhanTestPage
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
import com.example.quran.navigation.QiblaPage
import com.example.quran.navigation.SpecialDaysPage
import com.example.quran.feature.calendar.month.CalendarScreen
import com.example.quran.feature.calendar.CalendarSettingsScreen
import com.example.quran.feature.calendar.convert.ConvertScreen
import com.example.quran.feature.calendar.days.SpecialDaysScreen
import com.example.quran.feature.prayer.call.CallScreen
import com.example.quran.feature.prayer.settings.PrayerMethodScreen
import com.example.quran.feature.prayer.month.PrayerMonthScreen
import com.example.quran.feature.prayer.place.PrayerPlaceScreen
import com.example.quran.feature.prayer.settings.PrayerSettingsScreen
import com.example.quran.feature.prayer.times.PrayerTimesScreen
import com.example.quran.feature.prayer.qibla.QiblaScreen
import com.example.quran.core.design.scene.window.SceneView
import com.example.quran.core.scene.STARTING_SCENE
import com.example.quran.core.scene.painted.readyPlaces
import com.example.quran.entries.home.rememberHomeMoment

/** The prayer times and the calendar with the pages of their choices. */
internal fun EntryProviderScope<NavKey>.prayerAndCalendarEntries(wiring: State<ScreenWiring>) {
    entry<PrayerTimesPage> { wiring.value.PrayerTimesContent { wiring.value.back() } }
    entry<QiblaPage> {
        with(wiring.value) {
            QiblaScreen(prayer, platform.qiblaCompass, onOpenPlace = { open(PrayerPlacePage) }, onBack = { back() })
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
            CallScreen(prayer, call, prayerWindow(), onOpenPlace = { open(PrayerPlacePage) }, onOpenAdhanLook = { open(AdhanLookPage) }, onBack = { back() })
        }
    }
    entry<AdhanPage> { page ->
        with(wiring.value) {
            AdhanEntry(Prayer.valueOf(page.prayer), this, onClose = { back() })
        }
    }
    entry<AdhanTestPage> {
        AdhanEntry(prayer = null, wiring = wiring.value, onClose = {})
    }
    entry<AdhanLookPage> {
        with(wiring.value) {
            AdhanLookEntry(this, onBack = { back() })
        }
    }
    entry<PrayerMonthPage> {
        with(wiring.value) {
            PrayerMonthScreen(prayer, onOpenPlace = { open(PrayerPlacePage) }, onOpenMethod = { open(PrayerMethodPage) }, onSwapLead = { calendar.change { it.copy(lead = it.lead.other) } }, onBack = { back() })
        }
    }
    entry<CalendarPage> { wiring.value.CalendarContent { wiring.value.back() } }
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

// The home's picture in the light of this hour (a painting's shader draws its own sun or moon), or the starting scene while it is not on the phone. The quiet page and the plain sky
// have no view, so the card then shows the starting scene, the marbling, which is part of the app and always there.
@Composable
internal fun ScreenWiring.prayerWindow(): SceneView {
    val sky = rememberHomeMoment(prayer, calendar).sky
    return SceneView.of(home.settings.drawableWith(readyPlaces()).scene, sky)
        ?: checkNotNull(SceneView.of(STARTING_SCENE, sky)) { "The starting scene must be a painting, so the prayer times card has a picture when the home shows the quiet page" }
}

@Composable
internal fun ScreenWiring.CalendarContent(onReturn: () -> Unit) {
    CalendarScreen(calendar, onOpenDays = { open(SpecialDaysPage) }, onOpenConvert = { open(ConvertPage) }, onOpenSettings = { open(CalendarSettingsPage) }, onBack = onReturn)
}

@Composable
internal fun ScreenWiring.PrayerTimesContent(onReturn: () -> Unit) {
    PrayerTimesScreen(prayer, prayerWindow(), onOpenQibla = { open(QiblaPage) }, onOpenSettings = { open(PrayerSettingsPage) }, onOpenPlace = { open(PrayerPlacePage) }, onOpenMethod = { open(PrayerMethodPage) }, onOpenCalendar = { open(CalendarPage) }, onOpenMonth = { open(PrayerMonthPage) }, onOpenCall = { open(PrayerCallPage) }, onBack = onReturn)
}
