package com.example.quran.feature.prayer.settings

import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod

/**
 * What the page says about each method of the table: a short line of the numbers it holds and the notes that belong to it, always shown, and one longer text behind "Read more"
 * that is the same for every method. The numbers are read from the table itself (CalculationMethod.parameters), so the words cannot differ from what is calculated. The regions where a
 * method is used are not written, because none of our sources gives them (Project_Manag/Docs/Azan/Prayer_Times/calculation_Methods.md).
 */
object MethodWords {
    /** Name the app default in every compact summary. It never depends on which city the reader chose. */
    fun current(method: CalculationMethod): String {
        val name = if (method == CalculationMethod.Karachi) "Karachi" else method.displayName
        return if (method == PrayerSettings.DEFAULT_METHOD) "$name (default)" else name
    }

    /** "Fajr 18°, Isha 17°": the angles, or the minutes after Maghrib, as the method holds them. */
    fun summary(method: CalculationMethod): String {
        if (method == CalculationMethod.MoonsightingCommittee) return "Fajr and Isha from a seasonal formula of its own"
        val p = method.parameters
        val isha = if (p.ishaInterval > 0) "Isha ${p.ishaInterval} min after Maghrib" else "Isha ${degrees(p.ishaAngle)}"
        return "Fajr ${degrees(p.fajrAngle)}, $isha"
    }

    /** What the numbers mean in words, so the text under the chosen method says more than its name line does. */
    fun meaning(method: CalculationMethod): String {
        if (method == CalculationMethod.MoonsightingCommittee) {
            return "Fajr and Isha come from the seasonal formula of the Moonsighting Committee (moonsighting.com). It depends on the latitude and the time of year, and for Isha on the twilight you choose."
        }
        val p = method.parameters
        val isha = if (p.ishaInterval > 0) "Isha ${p.ishaInterval} minutes after Maghrib" else "Isha when it is ${degrees(p.ishaAngle)} below"
        return "Fajr begins when the sun is ${degrees(p.fajrAngle)} below the horizon, $isha."
    }

    /** What else the method holds, one sentence each: a Maghrib angle, built-in minutes, rounding, the Ramadan rule. */
    fun notes(method: CalculationMethod): List<String> {
        val p = method.parameters
        return buildList {
            if (p.maghribAngle > 0) add("Maghrib when the sun is ${degrees(p.maghribAngle)} below the horizon.")
            val built = with(p.methodAdjustments) { listOf("Fajr" to fajr, "sunrise" to sunrise, "Dhuhr" to dhuhr, "Asr" to asr, "Maghrib" to maghrib, "Isha" to isha) }.filter { it.second != 0 }
            built.forEach { (name, minutes) -> add(if (minutes > 0) "It adds $minutes min to $name." else "It takes ${-minutes} min from $name.") }
            if (method == CalculationMethod.UmmAlQura) add("Isha is 120 minutes after Maghrib in Ramadan.")
            if (method == CalculationMethod.DiyanetEurope) add("In summer, from 44.5° north, Fajr and Isha follow the calendar's own share of the night, as its tables do. It is worked out up to 60° north.")
            if (method == CalculationMethod.Singapore) add("Every time is rounded up to the next minute, as the Singapore timetable does.")
        }
    }

    /** The short text under the chosen method: what the numbers mean and the notes that belong to it. */
    fun short(method: CalculationMethod): String = (listOf(meaning(method)) + notes(method)).joinToString(" ")

    /** The longer text behind "Read more", the same for every method. */
    val long: String =
        "The angles say how far below the horizon the sun is at Fajr and at Isha, and the app works the times out from the sun for your place and day. " +
            "A method is how an authority chose those angles, so the method of the authority closest to you, or the one your community follows, is the usual choice. " +
            "An authority's own printed table can differ from a calculation by a minute or more, because it may add minutes of its own or round differently, so you can add or take away minutes on the settings page."

    private fun degrees(angle: Double): String = (if (angle % 1.0 == 0.0) angle.toInt().toString() else angle.toString()) + "°"
}
