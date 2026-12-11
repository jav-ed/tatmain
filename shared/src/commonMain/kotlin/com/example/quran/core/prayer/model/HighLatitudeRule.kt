// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, file adhan/src/commonMain/kotlin/com/batoulapps/adhan2/HighLatitudeRule.kt).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: package only, and the default is flagged as the owner's decision (Project_Manag/Live_Working/Owner_Checks/to_Decide.md).
package com.example.quran.core.prayer.model

/**
 * Rules for dealing with Fajr and Isha at places with high latitudes
 */
enum class HighLatitudeRule {
    /**
     * Fajr will never be earlier than the middle of the night, and Isha will never be later than
     * the middle of the night.
     */
    MIDDLE_OF_THE_NIGHT,

    /**
     * Fajr will never be earlier than the beginning of the last seventh of the night, and Isha will
     * never be later than the end of the first seventh of the night.
     */
    SEVENTH_OF_THE_NIGHT,

    /**
     * Similar to [HighLatitudeRule.SEVENTH_OF_THE_NIGHT], but instead of 1/7th, the fraction
     * of the night used is fajrAngle / 60 and ishaAngle / 60.
     */
    TWILIGHT_ANGLE;

    companion object {
        /**
         * What Adhan does when the reader has chosen nothing: one seventh above 48 degrees, the middle of the night below. Aladhan defaults to the angle
         * based way, so the two differ by up to 68 minutes for London in June. The default of the app is the owner's call, the screen shows the rule it used.
         */
        fun recommendedFor(coordinates: Coordinates): HighLatitudeRule {
            return if (coordinates.latitude > 48.0) {
                SEVENTH_OF_THE_NIGHT
            } else {
                MIDDLE_OF_THE_NIGHT
            }
        }
    }
}
