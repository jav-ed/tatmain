// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, file adhan/src/commonMain/kotlin/com/batoulapps/adhan2/internal/DoubleExtensions.kt).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: package only.
package com.example.quran.core.prayer.solar

import kotlin.math.PI

fun Double.toRadians() = this * PI / 180
fun Double.toDegrees() = (this * 180) / PI
