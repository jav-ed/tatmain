// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, file adhan/src/commonMain/kotlin/com/batoulapps/adhan2/Prayer.kt).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: package only.
package com.example.quran.core.prayer.model

enum class Prayer {
    NONE,
    FAJR,
    SUNRISE,
    DHUHR,
    ASR,
    MAGHRIB,
    ISHA
}
