// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, file adhan/src/commonMain/kotlin/com/batoulapps/adhan2/internal/DoubleUtil.kt).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: package only.
package com.example.quran.core.prayer.solar

import kotlin.math.floor
import kotlin.math.roundToInt

internal object DoubleUtil {
    fun normalizeWithBound(value: Double, max: Double): Double {
        return value - max * floor(value / max)
    }

    fun unwindAngle(value: Double): Double {
        return normalizeWithBound(value, 360.0)
    }

    fun closestAngle(angle: Double): Double {
        return if (angle >= -180 && angle <= 180) {
            angle
        } else angle - 360 * (angle / 360).roundToInt()
    }
}
