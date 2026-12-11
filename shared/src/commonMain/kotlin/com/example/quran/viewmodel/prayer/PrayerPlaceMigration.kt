package com.example.quran.viewmodel.prayer

import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.PrayerSettingsStore
import com.example.quran.core.prayer.place.saved.PrayerPlaces

/** The stable ID makes restarting between the SQLite write and DataStore cleanup idempotent. */
internal suspend fun migratePrayerPlace(settings: PrayerSettings, places: PrayerPlaces, store: PrayerSettingsStore): PrayerSettings {
    if (settings.savedPlaceId != null || settings.place == null) return settings
    val previous = places.find(LEGACY_PLACE_ID)
    val saved = if (previous == null) places.create(settings.place, settings.adjustments, LEGACY_PLACE_ID) else {
        check(previous.place == settings.place && previous.adjustments == settings.adjustments) { "Legacy prayer-place migration disagrees with the existing migration record" }
        previous
    }
    val migrated = settings.copy(savedPlaceId = saved.id)
    store.save(migrated)
    return migrated
}

private const val LEGACY_PLACE_ID = "legacy-prayer-place"
