package com.example.quran.core.prayer.place

import com.example.quran.core.language.words.PrayerPlaceText
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.time.ZonedClock
import kotlin.math.round
import kotlinx.coroutines.flow.Flow

/** Why one reading of the phone's place did not give a place. Each one has its own words on the page (PlaceWords), because what the reader can do about it differs. */
enum class LocateProblem {
    /** The reader said no to the question of the phone. The app may ask again the next time. */
    PermissionDenied,

    /** The phone no longer shows the question (it was refused for good), so only the phone's settings can change it. */
    PermissionBlocked,

    /** Location is switched off in the phone's settings. */
    LocationOff,

    /** The phone has no source of an approximate place the app may use (no network place, and the app does not ask for GPS). */
    NoSource,

    /** The phone did not give a place in time. */
    TimedOut,
}

/** The answer of one reading: a point, or the reason there is none. */
sealed interface LocateResult {
    class Found(val coordinates: Coordinates, val radiusMetres: Double? = null) : LocateResult

    class Failed(val problem: LocateProblem) : LocateResult
}

/** These switches describe device settings, independent of permission and signal quality. */
data class LocationSwitches(val locationEnabled: Boolean, val gps: Gps, val permissionGranted: Boolean? = null) {
    enum class Gps { Enabled, Disabled, Unavailable }
}

/**
 * One reading of where the phone is, made only when the reader taps "Use my place" (never in the background, never repeated, never kept). The phone asks the reader first;
 * the app asks for the approximate place only. The platforms implement it (Android: LocationManager, iOS: CoreLocation, no library and no Google Play Services); a device that
 * cannot, like the desktop, has none, and the page then does not offer the button. Project_Manag/Docs/Azan/Prayer_Times/place_Sources.md.
 */
interface PlaceLocator {
    /** Exposed only by platforms that report the provider switches. Observing these never requests a fix. */
    val switches: Flow<LocationSwitches>? get() = null

    val openPermissionSettings: (() -> Unit)? get() = null
    val openLocationSettings: (() -> Unit)? get() = null

    suspend fun locate(): LocateResult
}

/** A locator that always gives the same answer: for the offscreen driver and for tests. The phones have their own. */
class FixedPlaceLocator(
    private val answer: LocateResult,
    override val switches: Flow<LocationSwitches>? = null,
) : PlaceLocator {
    override suspend fun locate(): LocateResult = answer
}

/** The place the app makes of one reading. */
object DevicePlace {
    /** Kept in the file in every language, so the place is known again; the reader sees [shownPlaceName]. */
    const val NAME = "My place"

    // The point is kept to two decimals, about a kilometre: the times differ by a few seconds over that, and the place that stays in the file tells less about the reader.
    private const val ROUND_TO = 100.0

    /** The text of a problem with the time zone of the phone, or null when it has a named one: the times are set in that zone, so a phone without one cannot be used. */
    fun zoneProblem(clock: ZonedClock): String? =
        if (clock.isKnown(clock.deviceZoneId)) null else PrayerPlaceText.zoneNotNamed(clock.deviceZoneId)

    /** The place of a reading: the point rounded, with the zone the phone is set to. Stops when the phone has no named zone, check [zoneProblem] first. */
    fun placeOf(reading: Coordinates, clock: ZonedClock): PrayerPlace {
        zoneProblem(clock)?.let { error(it) }
        return PrayerPlace(NAME, null, Coordinates(rounded(reading.latitude), rounded(reading.longitude)), clock.deviceZoneId)
    }

    // The 0.0 added turns a negative zero into a plain one, so a point just west of the meridian is not saved as -0.0.
    private fun rounded(degrees: Double): Double = round(degrees * ROUND_TO) / ROUND_TO + 0.0
}
