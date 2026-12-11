package com.example.quran.core.prayer

import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.HighLatitudeRule
import com.example.quran.core.prayer.model.Madhab
import com.example.quran.core.prayer.model.PrayerAdjustments
import com.example.quran.core.prayer.model.Shafaq
import com.example.quran.core.prayer.place.PrayerPlace

/** How a time of day is written. */
enum class ClockStyle(val label: String) {
    Hours24("24-hour"),
    Hours12("12-hour"),
}

/** What the page does for a day on which the sun does not rise or set at the place, where the usual angles cannot give times. */
enum class PolarChoice(val label: String) {
    /** Say so, plainly, and show no times (the default: no made up times). */
    Message("Tell me"),

    /** Show the times of the 48th parallel at the same longitude, and say that they are. */
    Parallel48("Use the 48th parallel"),
}

/**
 * Everything the reader chose for the prayer times. The place and the method are **not** chosen for the reader: until both are set the page asks (Project_Manag/Docs/Azan/
 * location_And_Privacy.md, a missing choice is a question, never a guess). The rest has the defaults of the docs: the Shafi'i way of Asr, the angle based rule for far north
 * places (owner's recommendation, 2026-10-11, see calculation_Methods.md), no added minutes, and the 24-hour clock.
 */
data class PrayerSettings(
    val place: PrayerPlace? = null,
    val method: CalculationMethod? = null,
    val madhab: Madhab = Madhab.SHAFI,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.TWILIGHT_ANGLE,
    val adjustments: PrayerAdjustments = PrayerAdjustments(),
    val shafaq: Shafaq = Shafaq.GENERAL,
    val clock: ClockStyle = ClockStyle.Hours24,
    val polar: PolarChoice = PolarChoice.Message,
    /** The minutes before Fajr that the Ramadan helper calls Imsak, the reader's own choice: 0 is none, and the fast is then counted from Fajr itself. */
    val imsakMinutes: Int = 0,
    /** Source of [place] and [adjustments] after the one-time single-place migration. */
    val savedPlaceId: String? = null,
) {
    init {
        require(savedPlaceId == null || (savedPlaceId.isNotBlank() && place != null)) { "An active saved prayer place needs a nonblank ID and resolved location" }
        require(imsakMinutes in IMSAK_CHOICES) { "Imsak is one of $IMSAK_CHOICES minutes before Fajr, $imsakMinutes was given" }
        require(method != CalculationMethod.Other) { "The reader's own angles are not offered yet, a method of the table has to be chosen" }
        listOf(adjustments.fajr, adjustments.sunrise, adjustments.dhuhr, adjustments.asr, adjustments.maghrib, adjustments.isha).forEach {
            require(it in -MAX_ADJUSTMENT_MINUTES..MAX_ADJUSTMENT_MINUTES) { "An adjustment is at most $MAX_ADJUSTMENT_MINUTES minutes either way, $it was given" }
        }
    }

    companion object {
        /** The minutes before Fajr the reader can choose for Imsak (0 is none), the span the countries that call it have in practice. */
        val IMSAK_CHOICES = listOf(0, 5, 10, 15, 20)

        /** An hour either way: more than that is a wrong method or a wrong place, not an adjustment. */
        const val MAX_ADJUSTMENT_MINUTES = 60

        /** The methods the reader can choose from, by name, so a long list can be scanned without knowing the order of our table. */
        val methods: List<CalculationMethod> = CalculationMethod.entries.filter { it != CalculationMethod.Other }.sortedBy { it.displayName }
    }
}
