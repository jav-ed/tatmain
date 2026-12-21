// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, file adhan/src/commonMain/kotlin/com/batoulapps/adhan2/CalculationMethod.kt).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: the methods are one table of data (name, angles, interval, adjustments) with the entries named in PascalCase; the numbers of Adhan's twelve are as upstream.
// The sources of every number are in Project_Manag/Docs/Azan/Prayer_Times/calculation_Methods.md.
package com.example.quran.core.prayer.model

/**
 * Standard calculation methods for calculating prayer times. [displayName] is how the screen names it; the rest is the data of [parameters].
 */
enum class CalculationMethod(
    val displayName: String,
    private val fajrAngle: Double,
    private val ishaAngle: Double = 0.0,
    private val ishaInterval: Int = 0,
    private val maghribAngle: Double = 0.0,
    private val methodAdjustments: PrayerAdjustments = PrayerAdjustments(),
    private val rounding: Rounding = Rounding.NEAREST,
) {
    /** Muslim World League, a Fajr angle of 18 and an Isha angle of 17. */
    MuslimWorldLeague("Muslim World League", fajrAngle = 18.0, ishaAngle = 17.0, methodAdjustments = PrayerAdjustments(dhuhr = 1)),

    /** Egyptian General Authority of Survey, a Fajr angle of 19.5 and an Isha angle of 17.5. */
    Egyptian("Egyptian General Authority of Survey", fajrAngle = 19.5, ishaAngle = 17.5, methodAdjustments = PrayerAdjustments(dhuhr = 1)),

    /** University of Islamic Sciences, Karachi, a Fajr angle of 18 and an Isha angle of 18. */
    Karachi("University of Islamic Sciences, Karachi", fajrAngle = 18.0, ishaAngle = 18.0, methodAdjustments = PrayerAdjustments(dhuhr = 1)),

    /**
     * Umm al-Qura University, Makkah, a Fajr angle of 18.5 and Isha 90 minutes after Maghrib. Isha is 120 minutes in Ramadan, the rule that needs the Hijri
     * date and is applied by the caller (Project_Manag/Docs/Azan/features.md, Z11), not here.
     */
    UmmAlQura("Umm al-Qura University, Makkah", fajrAngle = 18.5, ishaInterval = 90),

    /** Dubai, Fajr and Isha angles of 18.2 degrees, with the adjustments that bring the calculation to the Dubai timetable (Adhan calls it the Gulf Region). */
    Dubai("Dubai", fajrAngle = 18.2, ishaAngle = 18.2, methodAdjustments = PrayerAdjustments(sunrise = -3, dhuhr = 3, asr = 3, maghrib = 3)),

    /** Moonsighting Committee, a Fajr angle of 18 and an Isha angle of 18 with the seasonal adjustment of its own formula. */
    MoonsightingCommittee("Moonsighting Committee Worldwide", fajrAngle = 18.0, ishaAngle = 18.0, methodAdjustments = PrayerAdjustments(dhuhr = 5, maghrib = 3)),

    /** The ISNA method, a Fajr angle of 15 and an Isha angle of 15. */
    NorthAmerica("Islamic Society of North America", fajrAngle = 15.0, ishaAngle = 15.0, methodAdjustments = PrayerAdjustments(dhuhr = 1)),

    /** Kuwait, a Fajr angle of 18 and an Isha angle of 17.5. */
    Kuwait("Kuwait", fajrAngle = 18.0, ishaAngle = 17.5),

    /** Qatar, a modified Umm al-Qura with a Fajr angle of 18. */
    Qatar("Qatar", fajrAngle = 18.0, ishaInterval = 90),

    /** Singapore, a Fajr angle of 20 and an Isha angle of 18, with every time rounded up to the minute. */
    Singapore("Majlis Ugama Islam Singapura", fajrAngle = 20.0, ishaAngle = 18.0, methodAdjustments = PrayerAdjustments(dhuhr = 1), rounding = Rounding.UP),

    /** Diyanet, Turkey, a Fajr angle of 18 and an Isha angle of 17. */
    Turkey("Diyanet, Turkey", fajrAngle = 18.0, ishaAngle = 17.0, methodAdjustments = PrayerAdjustments(sunrise = -7, dhuhr = 5, asr = 4, maghrib = 7)),

    // The methods below are not in Adhan. Each is its authority's angles (praytimes.org and Aladhan agree on the angles of the first seven, Aladhan alone gives the rest,
    // see Project_Manag/Docs/Azan/Prayer_Times/calculation_Methods.md) and was checked against Aladhan's own times by Code/Development/Prayer_Check.

    /** Shia Ithna-Ashari, Leva Institute, Qum (Jafari): Fajr at 16, Isha at 14 and Maghrib when the sun is 4 degrees below the horizon. */
    Jafari("Shia Ithna-Ashari, Leva Institute, Qum", fajrAngle = 16.0, ishaAngle = 14.0, maghribAngle = 4.0),

    /** Institute of Geophysics, University of Tehran: Fajr at 17.7, Isha at 14 and Maghrib when the sun is 4.5 degrees below the horizon. */
    Tehran("Institute of Geophysics, University of Tehran", fajrAngle = 17.7, ishaAngle = 14.0, maghribAngle = 4.5),

    /** Union Organization Islamic de France: Fajr and Isha at 12. */
    FranceUoif("Union Organization Islamic de France", fajrAngle = 12.0, ishaAngle = 12.0),

    /** Spiritual Administration of Muslims of Russia: Fajr at 16 and Isha at 15. */
    Russia("Spiritual Administration of Muslims of Russia", fajrAngle = 16.0, ishaAngle = 15.0),

    /** Gulf Region: Fajr at 19.5 and Isha 90 minutes after Maghrib. */
    GulfRegion("Gulf Region", fajrAngle = 19.5, ishaInterval = 90),

    /** Jabatan Kemajuan Islam Malaysia: Fajr at 20 and Isha at 18. */
    Jakim("Jabatan Kemajuan Islam Malaysia (JAKIM)", fajrAngle = 20.0, ishaAngle = 18.0),

    /** Kementerian Agama Republik Indonesia: Fajr at 20 and Isha at 18. */
    Kemenag("Kementerian Agama Republik Indonesia", fajrAngle = 20.0, ishaAngle = 18.0),

    /** Tunisia: Fajr and Isha at 18. */
    Tunisia("Tunisia", fajrAngle = 18.0, ishaAngle = 18.0),

    /** Algeria: Fajr at 18 and Isha at 17. */
    Algeria("Algeria", fajrAngle = 18.0, ishaAngle = 17.0),

    /** Morocco: Fajr at 19 and Isha at 17, the angles only. The ministry's own table adds minutes that we have not read yet (open task of the Libraries page). */
    Morocco("Morocco", fajrAngle = 19.0, ishaAngle = 17.0),

    /** Comunidade Islamica de Lisboa: Fajr at 18, Maghrib 3 minutes after sunset and Isha 77 minutes after that. */
    Portugal("Comunidade Islamica de Lisboa", fajrAngle = 18.0, ishaInterval = 77, methodAdjustments = PrayerAdjustments(maghrib = 3, isha = 3)),

    /** Ministry of Awqaf, Jordan: Fajr and Isha at 18 and Maghrib 5 minutes after sunset. */
    Jordan("Ministry of Awqaf, Jordan", fajrAngle = 18.0, ishaAngle = 18.0, methodAdjustments = PrayerAdjustments(maghrib = 5)),

    // In neither Adhan nor Aladhan: read from the calendar's own published criteria and checked against Diyanet's tables.

    /**
     * Diyanet, Europe: the joint calendar of Diyanet, DITIB, IGMG and other communities in Europe, in use since 2023. Fajr at 18, Isha at 16, Diyanet's minutes, and its own
     * summer rule from 44.5 degrees north (EuropeanJointCalendar.kt). Checked against Diyanet's 2026 tables (Project_Manag/Docs/Azan/Prayer_Times/calculation_Methods.md).
     */
    DiyanetEurope("Diyanet, Europe", fajrAngle = 18.0, ishaAngle = 16.0, methodAdjustments = PrayerAdjustments(sunrise = -7, dhuhr = 5, asr = 4, maghrib = 7)),

    /** The reader's own angles: the method of a [CalculationParameters] that was not made from the table. */
    Other("Custom", fajrAngle = 0.0);

    /** True for a method whose own rule sets Fajr and Isha where the twilight lasts long, so the reader's rule for far north places is not used. */
    val bringsItsOwnSummerRule: Boolean
        get() = this == MoonsightingCommittee || this == DiyanetEurope

    /** The parameters of this method as the calculation takes them. */
    val parameters: CalculationParameters
        get() = CalculationParameters(
            fajrAngle = fajrAngle,
            ishaAngle = ishaAngle,
            ishaInterval = ishaInterval,
            maghribAngle = maghribAngle,
            method = this,
            methodAdjustments = methodAdjustments,
            rounding = rounding,
        )
}
