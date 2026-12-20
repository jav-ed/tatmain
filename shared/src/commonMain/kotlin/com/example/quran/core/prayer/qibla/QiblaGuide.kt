package com.example.quran.core.prayer.qibla

import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.DevicePlace
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.solar.QiblaUtil
import com.example.quran.core.prayer.times.Qibla
import kotlinx.coroutines.flow.Flow
import kotlin.math.*

/** A cold stream. Only the visible finder needs the sensors. Degrees clockwise from true north. */
fun interface QiblaCompass {
    fun readings(place: Coordinates): Flow<CompassReading>
}

sealed interface CompassReading {
    enum class Issue : CompassReading { Starting, Unavailable, Stale, Tilted, Interference, Uncertain }
    data class Heading(val northDegrees: Double, val errorDegrees: Double?) : CompassReading
}

/** The shortest clockwise turn, negative for left. Also used for smoothing across north. */
fun turnTo(from: Double, to: Double): Double = ((to - from) % 360 + 540) % 360 - 180

data class QiblaBearing(val degrees: Double, val kilometres: Double) {
    val label: String get() = "${degrees.roundToInt() % 360}°"
}

// A saved device fix has already been rounded to about a kilometre. A city is only its centre.
fun PrayerPlace.qiblaBearing(): QiblaBearing? =
    bearingFrom(coordinates, if (country != null || name == DevicePlace.NAME) 1000.0 else null)

// At either end of the great circle a city centre or a coarse fix can give an arbitrary direction.
fun bearingFrom(place: Coordinates, radiusMetres: Double? = null): QiblaBearing? {
    val target = QiblaUtil.MAKKAH
    val rad = PI / 180
    val hav = sin((place.latitude - target.latitude) * rad / 2).pow(2) +
        cos(place.latitude * rad) * cos(target.latitude * rad) *
        sin((place.longitude - target.longitude) * rad / 2).pow(2)
    val angle = 2 * asin(sqrt(hav.coerceIn(0.0, 1.0)))
    val distance = 6371.0 * angle
    val baseline = 6371.0 * sin(angle)
    // A reported radius spanning more than about five degrees is too wide for turn guidance.
    if (baseline < max(0.1, (radiusMetres ?: 0.0) / 1000 / sin(5 * rad)) || abs(place.latitude) == 90.0) return null
    return QiblaBearing(Qibla(place).direction, distance)
}

/** Sensor quality limits are guidance thresholds, not a guarantee of absolute accuracy. */
fun compassIssue(
    upright: Double,
    fieldDifference: Double,
    reliable: Boolean,
    errorDegrees: Double?,
): CompassReading.Issue? = when {
    upright < cos(35 * PI / 180) -> CompassReading.Issue.Tilted
    abs(fieldDifference) > 15.0 -> CompassReading.Issue.Interference
    !reliable || (errorDegrees != null && errorDegrees > 15) -> CompassReading.Issue.Uncertain
    else -> null
}
