// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, file adhan/src/commonMain/kotlin/com/batoulapps/adhan2/model/Shafaq.kt).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: package only.
package com.example.quran.core.prayer.model

/**
 * Shafaq is the twilight in the sky. Different madhabs define the appearance of
 * twilight differently. These values are used by the MoonsightingComittee method
 * for the different ways to calculate Isha.
 */
enum class Shafaq {
    // General is a combination of Ahmer and Abyad.
    GENERAL,

    // Ahmar means the twilight is the red glow in the sky. Used by the Shafi, Maliki, and Hanbali madhabs.
    AHMER,

    // Abyad means the twilight is the white glow in the sky. Used by the Hanafi madhab.
    ABYAD
}
