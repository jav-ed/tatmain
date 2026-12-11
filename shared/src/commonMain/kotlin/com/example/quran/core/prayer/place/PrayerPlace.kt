package com.example.quran.core.prayer.place

import com.example.quran.core.prayer.model.Coordinates

/**
 * A place the prayer times are worked out for: a name to show, where it is, and the time zone of its clocks. The zone is part of the place and never taken from the
 * phone, so a reader who looks at the times of another city sees that city's own local time ([zoneId] is a name of the time zone database, like Asia/Riyadh).
 * [country] is null for a place the reader typed in by its coordinates.
 */
data class PrayerPlace(val name: String, val country: String?, val coordinates: Coordinates, val zoneId: String) {
    init {
        require(name.isNotBlank()) { "A place needs a name to show, even one the reader typed in by its coordinates" }
        require(!name.contains('\n') && !name.contains('|')) { "The name of a place has no line break and no bar: '$name'" }
        require(zoneId.isNotBlank()) { "The place '$name' has no time zone" }
    }

    /** "Riyadh, Saudi Arabia", or the name alone for a place typed in. */
    val title: String get() = if (country == null) name else "$name, $country"
}
