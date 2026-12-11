// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, file adhan/src/commonMain/kotlin/com/batoulapps/adhan2/Qibla.kt).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: package and imports only, and the unused Makkah constant of the class is left out (the calculation holds its own).
package com.example.quran.core.prayer.times

import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.solar.QiblaUtil

/** The direction of the Kaaba from a place, in degrees clockwise from true north (not magnetic north). */
class Qibla(coordinates: Coordinates) {
    val direction: Double = QiblaUtil.calculateQiblaDirection(coordinates)
}
