// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, file adhan/src/commonMain/kotlin/com/batoulapps/adhan2/Coordinates.kt).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: a data class, so two places with the same numbers are equal, and the message of a wrong number names the number.
package com.example.quran.core.prayer.model

/**
 * Coordinates representing a particular place, in degrees: latitude north is positive, longitude east is positive.
 */
data class Coordinates(
    val latitude: Double,
    val longitude: Double,
) {
    init {
        require(latitude in -90.0..90.0) { "Latitude must be between -90 and 90 degrees, it is $latitude" }
        require(longitude in -180.0..180.0) { "Longitude must be between -180 and 180 degrees, it is $longitude" }
    }
}
