package com.example.quran.feature.prayer.settings

import com.example.quran.core.language.words.PrayerNamesText
import com.example.quran.core.language.words.PrayerSettingsText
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
        return if (method == PrayerSettings.DEFAULT_METHOD) PrayerSettingsText.isDefault(name) else name
    }

    /** "Fajr 18°, Isha 17°": the angles, or the minutes after Maghrib, as the method holds them. */
    fun summary(method: CalculationMethod): String {
        if (method == CalculationMethod.MoonsightingCommittee) return PrayerSettingsText.seasonal
        val p = method.parameters
        val isha = if (p.ishaInterval > 0) PrayerSettingsText.ishaAfterShort(p.ishaInterval) else PrayerSettingsText.ishaAngle(degrees(p.ishaAngle))
        return PrayerSettingsText.angles(degrees(p.fajrAngle), isha)
    }

    /** What the numbers mean in words, so the text under the chosen method says more than its name line does. */
    fun meaning(method: CalculationMethod): String {
        if (method == CalculationMethod.MoonsightingCommittee) {
            return PrayerSettingsText.seasonalMeaning
        }
        val p = method.parameters
        val isha = if (p.ishaInterval > 0) PrayerSettingsText.ishaAfter(p.ishaInterval) else PrayerSettingsText.ishaBelow(degrees(p.ishaAngle))
        return PrayerSettingsText.fajrBelow(degrees(p.fajrAngle), isha)
    }

    /** What else the method holds, one sentence each: a Maghrib angle, built-in minutes, rounding, the Ramadan rule. */
    fun notes(method: CalculationMethod): List<String> {
        val p = method.parameters
        return buildList {
            if (p.maghribAngle > 0) add(PrayerSettingsText.maghribBelow(degrees(p.maghribAngle)))
            val built = with(p.methodAdjustments) { listOf(PrayerNamesText.fajr to fajr, PrayerNamesText.sunriseInSentence to sunrise, PrayerNamesText.dhuhr to dhuhr, PrayerNamesText.asr to asr, PrayerNamesText.maghrib to maghrib, PrayerNamesText.isha to isha) }.filter { it.second != 0 }
            built.forEach { (name, minutes) -> add(if (minutes > 0) PrayerSettingsText.adds(minutes, name) else PrayerSettingsText.takes(-minutes, name)) }
            if (method == CalculationMethod.UmmAlQura) add(PrayerSettingsText.makkahRamadan)
            if (method == CalculationMethod.DiyanetEurope) add(PrayerSettingsText.europeSummer)
            if (method == CalculationMethod.Singapore) add(PrayerSettingsText.roundedUp)
        }
    }

    /** The short text under the chosen method: what the numbers mean and the notes that belong to it. */
    fun short(method: CalculationMethod): String = (listOf(meaning(method)) + notes(method)).joinToString(" ")

    /** The longer text behind "Read more", the same for every method. */
    val long: String =
        PrayerSettingsText.aboutMethods

    private fun degrees(angle: Double): String = (if (angle % 1.0 == 0.0) angle.toInt().toString() else angle.toString()) + "°"
}
