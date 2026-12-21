package com.example.quran.core.prayer.model

import com.example.quran.core.prayer.times.PrayerTimes
import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The table of methods, pinned number by number. A number here is a decision (Project_Manag/Docs/Azan/Prayer_Times/calculation_Methods.md names the sources of each), so changing one has
 * to show in this file's diff and not only in the table. Adhan's twelve are as upstream; the others were checked against Aladhan's times by `Code/Development/Prayer_Check`.
 */
class CalculationMethodTableTest {
    private class Row(
        val method: CalculationMethod,
        val fajr: Double,
        val isha: Double = 0.0,
        val interval: Int = 0,
        val maghribAngle: Double = 0.0,
        val adjustments: PrayerAdjustments = PrayerAdjustments(),
        val rounding: Rounding = Rounding.NEAREST,
    )

    private val table = listOf(
        Row(CalculationMethod.MuslimWorldLeague, 18.0, 17.0, adjustments = PrayerAdjustments(dhuhr = 1)),
        Row(CalculationMethod.Egyptian, 19.5, 17.5, adjustments = PrayerAdjustments(dhuhr = 1)),
        Row(CalculationMethod.Karachi, 18.0, 18.0, adjustments = PrayerAdjustments(dhuhr = 1)),
        Row(CalculationMethod.UmmAlQura, 18.5, interval = 90),
        Row(CalculationMethod.Dubai, 18.2, 18.2, adjustments = PrayerAdjustments(sunrise = -3, dhuhr = 3, asr = 3, maghrib = 3)),
        Row(CalculationMethod.MoonsightingCommittee, 18.0, 18.0, adjustments = PrayerAdjustments(dhuhr = 5, maghrib = 3)),
        Row(CalculationMethod.NorthAmerica, 15.0, 15.0, adjustments = PrayerAdjustments(dhuhr = 1)),
        Row(CalculationMethod.Kuwait, 18.0, 17.5),
        Row(CalculationMethod.Qatar, 18.0, interval = 90),
        Row(CalculationMethod.Singapore, 20.0, 18.0, adjustments = PrayerAdjustments(dhuhr = 1), rounding = Rounding.UP),
        Row(CalculationMethod.Turkey, 18.0, 17.0, adjustments = PrayerAdjustments(sunrise = -7, dhuhr = 5, asr = 4, maghrib = 7)),
        Row(CalculationMethod.Jafari, 16.0, 14.0, maghribAngle = 4.0),
        Row(CalculationMethod.Tehran, 17.7, 14.0, maghribAngle = 4.5),
        Row(CalculationMethod.FranceUoif, 12.0, 12.0),
        Row(CalculationMethod.Russia, 16.0, 15.0),
        Row(CalculationMethod.GulfRegion, 19.5, interval = 90),
        Row(CalculationMethod.Jakim, 20.0, 18.0),
        Row(CalculationMethod.Kemenag, 20.0, 18.0),
        Row(CalculationMethod.Tunisia, 18.0, 18.0),
        Row(CalculationMethod.Algeria, 18.0, 17.0),
        Row(CalculationMethod.Morocco, 19.0, 17.0),
        Row(CalculationMethod.Portugal, 18.0, interval = 77, adjustments = PrayerAdjustments(maghrib = 3, isha = 3)),
        Row(CalculationMethod.Jordan, 18.0, 18.0, adjustments = PrayerAdjustments(maghrib = 5)),
        Row(CalculationMethod.DiyanetEurope, 18.0, 16.0, adjustments = PrayerAdjustments(sunrise = -7, dhuhr = 5, asr = 4, maghrib = 7)),
        Row(CalculationMethod.Other, 0.0),
    )

    @Test
    fun everyNumberOfEveryMethodIsTheOneThatWasChecked() {
        assertEquals(CalculationMethod.entries.toSet(), table.map { it.method }.toSet(), "a method is missing from the pinned table, or one was added without a decision")
        for (row in table) {
            val p = row.method.parameters
            val name = row.method.displayName
            assertEquals(row.fajr, p.fajrAngle, "$name Fajr angle")
            assertEquals(row.isha, p.ishaAngle, "$name Isha angle")
            assertEquals(row.interval, p.ishaInterval, "$name Isha interval")
            assertEquals(row.maghribAngle, p.maghribAngle, "$name Maghrib angle")
            assertEquals(row.adjustments, p.methodAdjustments, "$name adjustments")
            assertEquals(row.rounding, p.rounding, "$name rounding")
        }
    }

    @Test
    fun aMaghribAngleMeansMaghribComesAQuarterOfAnHourAfterSunsetAtLowLatitudes() {
        val makkah = Coordinates(21.4225, 39.8262)
        for (day in listOf(CalendarDay(2026, 3, 21), CalendarDay(2026, 6, 21), CalendarDay(2026, 12, 21))) {
            // Kuwait has Maghrib at sunset and no adjustment, so the difference is the time the sun needs to go from sunset to the angle.
            val sunset = PrayerTimes(makkah, day, CalculationMethod.Kuwait.parameters).maghrib
            val tehran = PrayerTimes(makkah, day, CalculationMethod.Tehran.parameters).maghrib
            val jafari = PrayerTimes(makkah, day, CalculationMethod.Jafari.parameters).maghrib
            assertEquals(true, (tehran - sunset) in 13 * 60..19 * 60, "Tehran on $day: ${(tehran - sunset) / 60} min after sunset")
            assertEquals(true, jafari < tehran && (jafari - sunset) in 12 * 60..18 * 60, "Jafari on $day: ${(jafari - sunset) / 60} min after sunset")
        }
    }
}
