package com.example.quran.feature.prayer.place

import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.LocateProblem
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.ZonedClock
import kotlin.math.abs
import kotlin.math.round

/** What the pages say about a place under its name: the country, the point where two places read alike, and how far its clock is from the world's. Our own words around numbers. */
object PlaceWords {
    /** Said where a place cannot be used because the phone's time zone data does not have its zone (an old phone and a new zone). The name of the zone is not said, it means nothing to the reader. */
    const val ZONE_NOT_KNOWN = "This phone does not know the time zone of this place yet, so it cannot be used here. An update of the phone may bring it."

    /** What the page says when one reading of the phone's place gave none, and what the reader can do about it. */
    fun locateProblem(problem: LocateProblem): String = when (problem) {
        LocateProblem.PermissionDenied -> "The phone did not allow it. You can tap Use my place again, or choose a city or type the coordinates."
        LocateProblem.PermissionBlocked -> "The phone is not asking any more, so the app cannot ask. You can allow the place for this app in the phone's settings, or choose a city or type the coordinates."
        LocateProblem.LocationOff -> "Location is switched off on this phone. Switch it on in the phone's settings and tap Use my place again, or choose a city or type the coordinates."
        LocateProblem.NoSource -> "This phone has no way to tell the app where it is, because the app only asks for the approximate place. Choose a city or type the coordinates."
        LocateProblem.TimedOut -> "The phone could not tell where it is just now. Tap Use my place again, or choose a city or type the coordinates."
    }

    /**
     * "Saudi Arabia · UTC+3", with the point between when [withPoint] ("United States · 39.8° N 89.64° W · UTC-5"), without the country when [withCountry] is false (the name above
     * it already says it). Null where the phone does not know the zone of the place.
     */
    fun detail(place: PrayerPlace, clock: ZonedClock, withPoint: Boolean = false, withCountry: Boolean = true): String? {
        if (!clock.isKnown(place.zoneId)) return null
        val offset = TimeText.utcOffsetText(clock.offsetSeconds(place.zoneId, clock.nowUtcSeconds()))
        return listOfNotNull(place.country.takeIf { withCountry }, point(place.coordinates).takeIf { withPoint }, offset).joinToString(" · ")
    }

    /** "39.8° N 89.64° W", two decimals at most (about a kilometre), as much as a reader needs to tell two places of one name apart. */
    fun point(coordinates: Coordinates): String = "${degrees(coordinates.latitude)}° ${if (coordinates.latitude >= 0) "N" else "S"} ${degrees(coordinates.longitude)}° ${if (coordinates.longitude >= 0) "E" else "W"}"

    private fun degrees(value: Double): String = (round(abs(value) * HUNDRED) / HUNDRED).toString()

    private const val HUNDRED = 100.0
}
