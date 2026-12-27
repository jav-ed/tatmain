package com.example.quran.core.prayer

import com.example.quran.core.language.words.PrayerReasonsText
import com.example.quran.core.language.words.PrayerSettingsText
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.HighLatitudeRule
import com.example.quran.core.prayer.model.Madhab
import com.example.quran.core.prayer.model.PrayerAdjustments
import com.example.quran.core.prayer.model.Shafaq
import com.example.quran.core.prayer.place.PrayerPlace

/** How a time of day is written. */
enum class ClockStyle(private val labelWords: () -> String) {
    Hours24({ PrayerSettingsText.hours24 }),
    Hours12({ PrayerSettingsText.hours12 });

    val label: String get() = labelWords()
}

/** What the page does for a day on which the sun does not rise or set at the place, where the usual angles cannot give times. */
enum class PolarChoice(private val labelWords: () -> String) {
    /** Say so, plainly, and show no times (the default: no made up times). */
    Message({ PrayerSettingsText.tellMe }),

    /** Show the times of the 48th parallel at the same longitude, and say that they are. */
    Parallel48({ PrayerReasonsText.useParallel });

    val label: String get() = labelWords()
}

/**
 * Only the place needs an answer. One default method serves the day, month and calls. An explicit choice survives a change of place.
 * Asr, the high latitude rule and minute adjustments are independent of the method (Project_Manag/Docs/Azan/Prayer_Times/calculation_Methods.md).
 */
data class PrayerSettings(
    val place: PrayerPlace? = null,
    val method: CalculationMethod = DEFAULT_METHOD,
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
        val DEFAULT_METHOD = CalculationMethod.Karachi

        /** The minutes before Fajr the reader can choose for Imsak (0 is none), the span the countries that call it have in practice. */
        val IMSAK_CHOICES = listOf(0, 5, 10, 15, 20)

        /** An hour either way: more than that is a wrong method or a wrong place, not an adjustment. */
        const val MAX_ADJUSTMENT_MINUTES = 60

        /** The methods the reader can choose from, by name, so a long list can be scanned without knowing the order of our table. */
        val methods: List<CalculationMethod> = CalculationMethod.entries.filter { it != CalculationMethod.Other }.sortedBy { it.displayName }
    }
}
