// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, file adhan/src/commonMain/kotlin/com/batoulapps/adhan2/internal/QiblaUtil.kt).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: package, imports and sharing the destination with the Qibla finder.
package com.example.quran.core.prayer.solar

import com.example.quran.core.prayer.model.Coordinates
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

object QiblaUtil {
    val MAKKAH = Coordinates(21.4225241, 39.8261818)

    fun calculateQiblaDirection(coordinates: Coordinates): Double {
        // Equation from "Spherical Trigonometry For the use of colleges and schools" page 50
        val longitudeDelta: Double = MAKKAH.longitude.toRadians() - coordinates.longitude.toRadians()
        val latitudeRadians: Double = coordinates.latitude.toRadians()
        val term1: Double = sin(longitudeDelta)
        val term2: Double = cos(latitudeRadians) * tan(MAKKAH.latitude.toRadians())

        val term3: Double = sin(latitudeRadians) * cos(longitudeDelta)
        val angle: Double = atan2(term1, term2 - term3)
        return DoubleUtil.unwindAngle(angle.toDegrees())
    }
}
