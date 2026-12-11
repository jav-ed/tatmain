// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, file adhan/src/commonMain/kotlin/com/batoulapps/adhan2/Madhab.kt).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: package and imports only.
package com.example.quran.core.prayer.model

import com.example.quran.core.prayer.solar.ShadowLength
import com.example.quran.core.prayer.solar.ShadowLength.DOUBLE
import com.example.quran.core.prayer.solar.ShadowLength.SINGLE

/**
 * Madhab for determining how Asr is calculated
 */
enum class Madhab {
    /**
     * Shafi Madhab
     */
    SHAFI,

    /**
     * Hanafi Madhab
     */
    HANAFI;

    val shadowLength: ShadowLength
        get() = when (this) {
            SHAFI -> SINGLE
            HANAFI -> DOUBLE
        }
}
