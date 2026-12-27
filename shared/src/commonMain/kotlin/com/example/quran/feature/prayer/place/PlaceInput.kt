package com.example.quran.feature.prayer.place

import com.example.quran.core.language.words.PrayerPlaceText
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.time.ZonedClock
import com.example.quran.core.time.unknownZoneMessage

/**
 * A place typed in by its coordinates: what the reader wrote in the four fields, and the first thing wrong with it in words, or the place. A comma is accepted for the point of a
 * decimal number, because many keyboards give one. Nothing is repaired: a latitude outside the globe or a time zone the phone does not know is named, and no place is made.
 */
class PlaceInput(val name: String, val latitude: String, val longitude: String, val zoneId: String) {
    val latitudeProblem: String? get() = problemOf(latitude, PrayerPlaceText.latitude, PrayerPlaceText.latitudeNeeded, LATITUDE_LIMIT, PrayerPlaceText.northPositive)
    val longitudeProblem: String? get() = problemOf(longitude, PrayerPlaceText.longitude, PrayerPlaceText.longitudeNeeded, LONGITUDE_LIMIT, PrayerPlaceText.eastPositive)

    fun zoneProblem(clock: ZonedClock): String? = when {
        zoneId.isBlank() -> PrayerPlaceText.zoneNeeded
        !clock.isKnown(zoneId.trim()) -> unknownZoneMessage(zoneId.trim())
        else -> null
    }

    /** The first problem of the four fields, or null when they make a place. */
    fun problem(clock: ZonedClock): String? = latitudeProblem ?: longitudeProblem ?: zoneProblem(clock)

    /** The place the fields make. It stops with the problem when they do not, so a button that makes it must only be offered while [problem] is null. */
    fun place(clock: ZonedClock): PrayerPlace {
        problem(clock)?.let { error(it) }
        val coordinates = Coordinates(number(latitude)!!, number(longitude)!!)
        val shown = name.trim().ifEmpty { "${latitude.trim().replace(',', '.')}, ${longitude.trim().replace(',', '.')}" }
        return PrayerPlace(shown, country = null, coordinates, zoneId.trim())
    }

    private fun problemOf(text: String, what: String, needed: String, limit: Double, sign: String): String? {
        if (text.isBlank()) return needed
        val value = number(text) ?: return PrayerPlaceText.isNumber(what, sign)
        return if (value in -limit..limit) null else PrayerPlaceText.isBetween(what, limit.toInt(), sign)
    }

    private fun number(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    private companion object {
        const val LATITUDE_LIMIT = 90.0
        const val LONGITUDE_LIMIT = 180.0
    }
}
