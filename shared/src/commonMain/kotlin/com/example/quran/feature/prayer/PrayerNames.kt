package com.example.quran.feature.prayer

import com.example.quran.core.prayer.model.Prayer

/**
 * The names of the six times as the page shows them: the English name and the Arabic one that goes with it. They are our own labels for times of the day, not Quran text.
 * On a Friday the Dhuhr time is the time of the Jumu'ah prayer and the page says so.
 */
object PrayerNames {
    fun title(prayer: Prayer, friday: Boolean = false): String = when (prayer) {
        Prayer.FAJR -> "Fajr"
        Prayer.SUNRISE -> "Sunrise"
        Prayer.DHUHR -> if (friday) "Jumu'ah" else "Dhuhr"
        Prayer.ASR -> "Asr"
        Prayer.MAGHRIB -> "Maghrib"
        Prayer.ISHA -> "Isha"
        Prayer.NONE -> error("Prayer.NONE is no time of the day and has no name")
    }

    fun arabic(prayer: Prayer, friday: Boolean = false): String = when (prayer) {
        Prayer.FAJR -> "الفجر"
        Prayer.SUNRISE -> "الشروق"
        Prayer.DHUHR -> if (friday) "الجمعة" else "الظهر"
        Prayer.ASR -> "العصر"
        Prayer.MAGHRIB -> "المغرب"
        Prayer.ISHA -> "العشاء"
        Prayer.NONE -> error("Prayer.NONE is no time of the day and has no name")
    }
}
