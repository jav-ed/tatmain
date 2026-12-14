# Azan: calculation methods

How the app computes the times and which methods it offers. Every number below was read in a source on 2026-10-11, not taken from memory. **Where two sources agree it says so, where only one gives the number it says that.**

## The sources

- [praytimes.org, calculation page](https://praytimes.org/docs/calculation): ten methods with the Fajr and Isha angle, the Asr, the high latitude rules, the formulas. A long standing reference by the author of the most used open library.
- [Aladhan, list of the methods](https://api.aladhan.com/v1/methods) (read as JSON): 24 methods, each with its parameters (Fajr, Isha, sometimes Maghrib and the midnight rule). The Aladhan page itself says to use the method of the authority closest to the reader.
- [Aladhan prayer times API](https://aladhan.com/prayer-times-api): used only to **check** our times, never to take values into the app.

## First use

**Karachi is the starting method** (owner, 2026-12-14). [PrayerSettings.DEFAULT_METHOD](../../../../shared/src/commonMain/kotlin/com/example/quran/core/prayer/PrayerSettings.kt) is the single source for the day, the month and calls. The [setup screen](../screens.md) names the default and offers a direct way to change it. Choosing a city never implies an authority, a school for Asr or consent to notifications.

An older installation may have a place without a saved method. Only an absent method uses the starting value. A saved choice survives changing or deleting a place. A malformed method still stops the load.

## The methods

Angles are degrees below the horizon. "Interval" is minutes after sunset (Maghrib). "2 sources" means praytimes.org and Aladhan give the same numbers, "1 source" means only Aladhan does, "experimental" is Aladhan's own label.

| Method | Fajr | Isha | Maghrib | Check |
| --- | --- | --- | --- | --- |
| Muslim World League | 18 | 17 | sunset | 2 sources |
| Islamic Society of North America (ISNA) | 15 | 15 | sunset | 2 sources |
| Egyptian General Authority of Survey | 19.5 | 17.5 | sunset | 2 sources |
| Umm al-Qura University, Makkah | 18.5 | interval 90 (120 in Ramadan, praytimes.org only) | sunset | 2 sources for the angle and the 90, the Ramadan rule from 1 |
| University of Islamic Sciences, Karachi | 18 | 18 | sunset | 2 sources |
| Institute of Geophysics, University of Tehran | 17.7 | 14 | angle 4.5 | 2 sources for Fajr and Isha, Maghrib and the Jafari midnight from Aladhan |
| Shia Ithna-Ashari, Leva Institute, Qum (Jafari) | 16 | 14 | angle 4 | 2 sources for Fajr and Isha, Maghrib and the Jafari midnight from Aladhan |
| Union Organization Islamic de France | 12 | 12 | sunset | 2 sources |
| Spiritual Administration of Muslims of Russia | 16 | 15 | sunset | 2 sources |
| Majlis Ugama Islam Singapura | 20 | 18 | sunset | 2 sources |
| Gulf Region | 19.5 | interval 90 | sunset | 1 source |
| Kuwait | 18 | 17.5 | sunset | 1 source |
| Qatar | 18 | interval 90 | sunset | 1 source |
| Jabatan Kemajuan Islam Malaysia (JAKIM) | 20 | 18 | sunset | 1 source |
| Kementerian Agama Republik Indonesia | 20 | 18 | sunset | 1 source |
| Tunisia | 18 | 18 | sunset | 1 source |
| Algeria | 18 | 17 | sunset | 1 source |
| Morocco | 19 | 17 | sunset | 1 source |
| Comunidade Islamica de Lisboa | 18 | interval 77 | sunset plus 3 minutes | 1 source |
| Ministry of Awqaf, Jordan | 18 | 18 | sunset plus 5 minutes | 1 source |
| Diyanet, Turkey | 18 | 17 | sunset | experimental (Aladhan's label) |
| Dubai | 18.2 | 18.2 | sunset | experimental (Aladhan's label, "based on research by the Batoul Apps team") |
| Custom | the reader's own | the reader's own | sunset | the reader |

**Moonsighting Committee Worldwide** is not a pair of angles (Aladhan lists it with a "shafaq" setting): it is a seasonal formula. It **can be offered**: Adhan's implementation of it equals the committee's own published London table to the minute, which Aladhan's does not (up to 5 minutes off, [Accuracy test](../../Investigation/Libraries/Azan/accuracy_Test.md)); the shafaq choice (general, red, white) comes with it (Z17). The authorities listed as "1 source" or "experimental" publish their own tables, which can differ from an angle based computation by a minute or more, so the method's page says "calculated from the angles, the authority's own table can differ by some minutes" and the reader can add minutes (Z6, built).

## Our table, checked against Aladhan (2026-10-11)

All 23 methods of the table above are in `core/prayer` as data (`CalculationMethod`, pinned number by number in `CalculationMethodTableTest`), with "Custom" for the reader's own. The times of every method were put against Aladhan's own (`Code/Development/Prayer_Check`, `compare_methods.py`, 17,664 days at eight places): at the six places where the high latitude rule does not matter **Fajr, sunrise, Maghrib and Isha are within one minute of Aladhan for every method and Asr within two**, with these named exceptions, each a difference in what Aladhan adds, not in the sun:

| Method | What differs from Aladhan | Why |
| --- | --- | --- |
| Tehran, Jafari | none: Maghrib at 4.5 and 4 degrees equals Aladhan's to the minute | the Maghrib angle we added to Adhan's calculation works |
| Jordan | none: Maghrib five minutes after sunset equals Aladhan's | |
| Portugal | Dhuhr is 5 minutes **earlier** than Aladhan's | Aladhan adds 5 minutes to Dhuhr, its method list names no such rule; we keep the angle and the 3 plus 77 minutes, and the authority's own table is the way to settle it |
| Morocco | Dhuhr and Maghrib are 5 minutes **earlier** than Aladhan's | the same: Aladhan adds 5 minutes to both, nothing in the lists says why. Open task: the ministry's own timetable ([Libraries](../../Investigation/Libraries/Azan/linker_Azan_Libraries.md)) |
| Dubai | sunrise 3 minutes **earlier** and Asr 3 minutes **later** than Aladhan's | Adhan's Dubai carries the minutes that make it equal the Dubai timetable; Aladhan's has none ("experimental") |
| Moonsighting Committee | Dhuhr 5 and Maghrib 3 minutes later than Aladhan's | Adhan's version equals the committee's own London table, Aladhan's does not ([Accuracy test](../../Investigation/Libraries/Azan/accuracy_Test.md)) |
| Makkah | Isha is exactly 30 minutes **earlier** than Aladhan's on the days of Ramadan (114 of the 560 Isha times of the check, all in March 2026) and equal on the other days | Aladhan adds the 30 minutes of Ramadan (90 becomes 120); we do the same when the calendar is there (Z11) |
| Egypt, Karachi, ISNA, MWL | Dhuhr one minute **later** than Aladhan's | Adhan's own minute, it matches the published tables of those places |
| Singapore | everything rounds **up**, one minute later on average | the method's own rule (the Singapore timetable is rounded up) |

**The middle of the night** is not settled by this: Adhan's `SunnahTimes` takes it from Maghrib to the next Fajr (the Jafari way) for every method, the standard way is from sunset to sunrise. The page counts the night from Maghrib to sunrise, and from Maghrib to Fajr for the Jafari and Tehran methods, and says which one it used (decided by default 2026-10-11, [to decide](../../../Live_Working/Owner_Checks/to_Decide.md)).

## The rules around the angles

- **Asr** (both sources): Shafi'i, Maliki, Jafari and Hanbali use the shadow of an object equal to its length plus the shadow at noon, the Hanafi way uses twice the length. The reader chooses; the default is the Shafi'i way, shown plainly.
- **Sunrise and sunset:** the sun at 0.833 degrees below the horizon, which accounts for the refraction of the air (praytimes.org). Height of the place is not used.
- **High latitudes** (praytimes.org): where Fajr and Isha cannot be found (the twilight does not end), the night between sunset and sunrise is shared: the middle of the night, one seventh of the night, or the angle based way (praytimes.org: with the twilight angle, Isha comes angle over 60 of the night after sunset and Fajr that part of the night before sunrise; the first test against a high latitude city confirms the exact reading before it is built). The app **tells the reader** when it used a rule and which, and keeps the default rule visible in the settings. Adhan's three rules each equal Aladhan's within one minute (London, Berlin, Oslo), but the two **default differently** above 48 degrees (one seventh of the night against angle based: London in June is 68 minutes apart in Fajr), so the default is a choice: **the angle based way**, decided by default on 2026-10-11 ([Owner checks](../../../Live_Working/Owner_Checks/to_Decide.md)). At 66 degrees and beyond, where the sun may not rise or set, the core stops with a descriptive error and the page says why and offers the times of the 48th parallel, named as that, never a silent fallback (built 2026-10-11).
- **Midnight:** the middle of the night is half way from sunset to sunrise; the Jafari way takes it from sunset to Fajr (praytimes.org).
- **Adjustments:** minutes per prayer, the reader's own (Z6).

## How the times are computed

**The code is Adhan's calculation, taken over into our own `core/prayer`** ([why and how](../../Decisions/prayer_And_Calendar_Code.md)): the sun's position for the day (declination, right ascension, the equation of time) from the formulas of Jean Meeus's *Astronomical Algorithms*, then each time from the hour angle of its angle; Dhuhr is the sun's transit. Times are kept to the second inside and shown to the minute, **rounded** the way each method does it (Singapore rounds up); the rule is in the tests. What we add to it: the Maghrib angle (Tehran, Jafari), the Ramadan rule of Makkah (Z11), the methods of this page as a data table, and a descriptive error where the sun does not rise or set.

**The check.** A time that is wrong by ten minutes is a wrong prayer. The investigation already ran the library on 14,720 combinations of method, place and day against Aladhan and on seven official timetables ([Accuracy test](../../Investigation/Libraries/Azan/accuracy_Test.md)); our port is tested with the same grid and has to give the same table. Tolerances, from that test: **one minute** for Fajr, sunrise, Maghrib and Isha, **two minutes** for Asr, and the named exceptions (Dhuhr plus one minute in four methods, the Ramadan Isha of Makkah, Moonsighting, Dubai and Morocco, where Aladhan itself differs from the official table). Fixtures come from **official timetables typed from their pages with the page named** and from the library's own output, not from Aladhan alone, and hold numbers only. The test says which prayer of which city differs.

## What the screen says about a method

Each method has a short text that is always shown ("Fajr at 18 degrees, Isha at 17 degrees. Published by the Muslim World League.") and a longer text behind "Read more" (what the angle means, that the authority's own table can differ, that the nearest authority is the right choice). The words follow the [natural voice](../../Brand/natural_Voice.md). **The regions where a method is used are not written in the app until a source for each is read**, because the sources we read do not give them.
