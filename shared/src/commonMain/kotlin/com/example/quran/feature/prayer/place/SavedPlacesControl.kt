package com.example.quran.feature.prayer.place

import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.place.saved.SavedPrayerPlace

/** Saved-place operations from the view model; the screen never writes a database or assigns an active ID itself. */
class SavedPlacesControl(
    val items: List<SavedPrayerPlace>,
    val add: (PrayerPlace) -> Unit,
    val select: (String) -> Unit,
    val rename: (String, String) -> Unit,
    val remove: (String) -> Unit,
)
