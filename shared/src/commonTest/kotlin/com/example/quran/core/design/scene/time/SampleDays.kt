package com.example.quran.core.design.scene.time

/** Three days as minutes after midnight: an ordinary one, a summer day far north with a short night, and one whose Isha falls after midnight. */
internal val SAMPLE_DAY = day(298, 374, 728, 930, 1081, 1171)
internal val NORTHERN_DAY = day(120, 230, 795, 1060, 1365, 1435)
internal val DAY_PAST_MIDNIGHT = day(150, 250, 800, 1070, 1390, 1505)

private fun day(fajr: Int, sunrise: Int, dhuhr: Int, asr: Int, maghrib: Int, isha: Int) =
    DayTimes(0, fajr * 60L, sunrise * 60L, dhuhr * 60L, asr * 60L, maghrib * 60L, isha * 60L)

internal fun momentAt(day: DayTimes, minute: Int): SkyMoment = SkyMoment.of(day, minute * 60L)
