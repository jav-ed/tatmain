// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, file adhan/src/commonMain/kotlin/com/batoulapps/adhan2/CalculationParameters.kt).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: a Maghrib angle for the methods where Maghrib is not at sunset (Tehran, Jafari), the method is a value of our table.
package com.example.quran.core.prayer.model

/**
 * Parameters used for PrayerTime calculation customization
 *
 * Note that, for many cases, you can use [CalculationMethod.parameters] to get a
 * pre-computed set of calculation parameters depending on one of the available
 * [CalculationMethod].
 */
data class CalculationParameters(
    // The angle of the sun used to calculate fajr
    val fajrAngle: Double = 0.0,

    // The angle of the sun used to calculate isha
    val ishaAngle: Double = 0.0,

    // Minutes after Maghrib (if set, the time for Isha will be Maghrib plus IshaInterval)
    val ishaInterval: Int = 0,

    // The angle of the sun below the horizon at Maghrib. 0 means Maghrib is at sunset, which is what most methods say. Tehran and Jafari give an angle.
    val maghribAngle: Double = 0.0,

    // The method used to do the calculation
    val method: CalculationMethod = CalculationMethod.Other,

    // The madhab used to calculate Asr
    val madhab: Madhab = Madhab.SHAFI,

    // Rules for placing bounds on Fajr and Isha for high latitude areas
    val highLatitudeRule: HighLatitudeRule? = null,

    // Used to optionally add or subtract a set amount of time from each prayer time
    val prayerAdjustments: PrayerAdjustments = PrayerAdjustments(),

    // Used for method adjustments
    val methodAdjustments: PrayerAdjustments = PrayerAdjustments(),

    // Rounding
    val rounding: Rounding = Rounding.NEAREST,

    // Twilight in the sky
    val shafaq: Shafaq = Shafaq.GENERAL,
) {
    init {
        require(maghribAngle >= 0.0) { "The angle of Maghrib below the horizon is 0 or more, it is $maghribAngle" }
    }

    data class NightPortions(val fajr: Double, val isha: Double)

    fun nightPortions(coordinates: Coordinates): NightPortions {
        return when (highLatitudeRule ?: HighLatitudeRule.recommendedFor(coordinates)) {
            HighLatitudeRule.MIDDLE_OF_THE_NIGHT -> {
                NightPortions(1.0 / 2.0, 1.0 / 2.0)
            }
            HighLatitudeRule.SEVENTH_OF_THE_NIGHT -> {
                NightPortions(1.0 / 7.0, 1.0 / 7.0)
            }
            HighLatitudeRule.TWILIGHT_ANGLE -> {
                NightPortions(this.fajrAngle / 60.0, this.ishaAngle / 60.0)
            }
        }
    }
}
