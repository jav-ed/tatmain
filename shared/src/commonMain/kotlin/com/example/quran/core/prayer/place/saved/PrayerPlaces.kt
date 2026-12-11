package com.example.quran.core.prayer.place.saved

import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.PrayerAdjustments
import com.example.quran.core.prayer.place.PrayerPlace

/** One privately saved place. The label is the reader's own; the city/source name stays intact. */
data class SavedPrayerPlace(val id: String, val label: String, val place: PrayerPlace, val adjustments: PrayerAdjustments) {
    init {
        require(id.isNotBlank()) { "A saved prayer place needs a nonblank ID" }
        require(label.isNotBlank() && '\n' !in label) { "A saved prayer place needs a one-line label" }
        PrayerSettings(place = place, adjustments = adjustments)
    }
}

/** Device-only location records; they are deliberately outside the personal-data backup/merge contract. */
interface PrayerPlaces {
    suspend fun all(): List<SavedPrayerPlace>
    suspend fun find(id: String): SavedPrayerPlace?
    suspend fun create(place: PrayerPlace, adjustments: PrayerAdjustments = PrayerAdjustments(), id: String? = null): SavedPrayerPlace
    suspend fun update(id: String, label: String, adjustments: PrayerAdjustments): SavedPrayerPlace
    suspend fun remove(id: String)
}
