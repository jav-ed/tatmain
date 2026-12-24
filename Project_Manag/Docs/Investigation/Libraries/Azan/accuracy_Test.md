# Accuracy test: Adhan against Aladhan and against official timetables

*Done on 2026-10-11. The question: can we trust the Adhan library's numbers, and where does it differ from Aladhan (the service we used for our earlier checks)? The answer decides the verdict in [Prayer time libraries](linker_Azan_Libraries.md).*

## The answer in one paragraph

With the same angles Adhan gives **the same Fajr, sunrise, Maghrib and Isha as Aladhan to the minute** at every place from Jakarta to Oslo (60 degrees north), under all three high latitude rules. The differences that exist are all **choices, not errors**: method adjustments (Adhan adds one minute to Dhuhr for four methods, Aladhan adds 30 minutes to Makkah's Isha in Ramadan), the default high latitude rule, and the Moonsighting Committee method, where the two disagree and **Adhan equals the committee's published London table to the minute while Aladhan is off by up to five minutes**. Against seven official timetables (450 days) Adhan is within one or two minutes everywhere, which is the rounding of those tables. At 69.6 degrees north in midsummer and midwinter Adhan **throws an error** and Aladhan **returns times that cannot be right**.

## How it was done

- **Adhan side:** the `commonMain` sources of `batoulapps/adhan-kotlin` (commit `e23d143`, 2026-08-20, version 0.0.7) compiled unchanged on the JVM with Kotlin 2.4.21 and kotlinx-datetime 0.8.0, in a small project outside the app: [Code/Development/Prayer_Check](../../../../../Code/Development/Prayer_Check). It prints every time in the local zone, rounded to the minute as the library does.
- **Aladhan side:** the monthly calendar of the public API (`api.aladhan.com/v1/calendar/<year>/<month>`) with the same coordinates, method number, school and time zone. Its answers are cached in the ignored `out/` folder, never committed.
- **The grid:** 19 of Aladhan's 23 methods, 8 places (Makkah, Cairo, Jakarta, Sydney, New York, Istanbul, London, Berlin), 3 months (March, June, December 2026), Shafi, and Hanafi for the Muslim World League. That is **14,720 combinations of method, place and day, so 88,320 prayer times**. Methods Adhan does not have are given as custom angles (Gulf, France, Russia, JAKIM, Kemenag, Tunisia, Algeria, Morocco). Left out because Adhan cannot express them: Jafari and Tehran (a Maghrib angle), Portugal and Jordan (their own Maghrib and Isha rules).
- **Difference** is always Adhan minus the other side, in whole minutes.
- **A second run** for the high latitude rules (London, Berlin, Oslo and Tromso, Muslim World League, each rule against Aladhan's `latitudeAdjustmentMethod` 1, 2 and 3, March, June, December).
- **A third run** against the official timetables that Adhan's own tests use: Ankara (24 days), Doha (12), Dubai (12), Kuwait City (12), London by the Moonsighting Committee (12), Makkah by Umm al-Qura (12) and Singapore (366). Those JSON files have **no licence**, so we read them from the clone and never copy them into our repo.

## Results at low latitudes (six places, Adhan minus Aladhan)

| What differs | Size | Why |
| --- | --- | --- |
| Fajr, sunrise, Maghrib, Isha for 15 methods | **0 to 1 minute on every day** | the astronomy is the same |
| Dhuhr for Muslim World League, Egypt, Karachi, ISNA | +1 minute | Adhan adds one minute to Dhuhr as a method adjustment, Aladhan does not |
| Singapore, all times | about +0.5, Dhuhr +1.5 | Adhan rounds up for this method and adds the Dhuhr minute |
| Dubai, sunrise and Asr | -3 and +3 | Adhan's Dubai adjustments follow the official Dubai timetable (checked below), Aladhan's do not |
| Morocco, Dhuhr and Maghrib | -5 and -5 | Aladhan's Morocco method is five minutes later for both, the plain 19 and 17 degrees we gave Adhan are not. Morocco's own timetable is not read yet, so we do not know which side follows the ministry |
| Makkah, Isha | -6 on average, 79 percent within one minute | Aladhan adds 30 minutes in Ramadan (19 days of March 2026 were Ramadan). Adhan's README says to add that by hand. We do it with the calendar |
| Moonsighting Committee | Fajr +3, Dhuhr +5, Maghrib +3, Isha -1 on average | two different implementations, see the official timetable below |
| Asr, every method | up to 2 minutes, 92 percent within one | a seasonal pattern: Adhan is later in March and earlier in December. The cause is not found (the sun's position for the day is the likely place) and it is inside what prayer time tables accept |

## Results at high latitudes

| Rule | London, Berlin, Oslo (51 to 60 degrees north) | Tromso (69.6 north) |
| --- | --- | --- |
| Middle of the night (1) | Fajr and Isha within **one minute** on all 92 days checked per place | March: most days within one minute, a few edge days differ (Fajr up to 58 minutes, Isha up to 9). June and December: **Adhan throws** |
| One seventh (2) | within one minute | March within one minute. June and December: **Adhan throws** |
| Angle based (3) | within one minute | March: Fajr up to 58 minutes on edge days, Isha within 2. June and December: **Adhan throws** |

**The default is what differs.** Adhan's own default is "one seventh of the night" above 48 degrees, Aladhan's is "angle based". With each side's default, London in June gives Fajr 68 minutes later and Isha 62 minutes earlier in Adhan. So the rule is a **setting the reader sees**, and our default is a decision, see [Azan features](../../../Azan/features.md).

At Tromso in June Aladhan returned 00:46 for Fajr, sunrise, sunset, Maghrib and Isha together, and in December a sunrise equal to the sunset (11:42) with Fajr at 06:28 and Isha at 16:44. Those are numbers, not prayer times. Adhan throws an error with **no message**, which our port gives a descriptive one (hard error rule), and the reader is offered a clearly named choice instead of a silent fallback.

## Results against the official timetables

Worst difference in minutes against the published table, per prayer (mean in brackets is below 0.5 everywhere for Adhan):

| Timetable | Adhan | Aladhan | Published rounding |
| --- | --- | --- | --- |
| Makkah, Umm al-Qura (12 days) | **0 on every prayer** | up to 1 (Asr) | adjusted by 1 |
| Doha, Qatar (12) | **0** | up to 1 (Asr) | adjusted by 2 |
| London, Moonsighting Committee (12) | **0 on every prayer** | up to 5 (Dhuhr), 3 (Maghrib), 2 (Asr) | adjusted by 1 |
| Dubai (12) | up to 1 | **up to 4 (sunrise and Asr)** | 1 |
| Kuwait City (12) | up to 2 | up to 2 | 2 |
| Ankara, Diyanet (24) | up to 2 (Isha) | up to 2 (Isha) | 2 |
| Singapore (366) | up to 2 (Asr) | up to 2 (Dhuhr and Asr, mean -1.5 for Dhuhr) | 2 |

## What this means

1. Adhan's calculation is **right**, to the accuracy that published tables have. It is better than Aladhan against official sources where the two differ (Moonsighting, Dubai, Singapore).
2. Our earlier plan to test against Aladhan with a tolerance of one minute stands for the angles, with the **named exceptions above** (Dhuhr plus one, Asr up to two, Makkah in Ramadan). The fixtures of our own tests should come from **official timetables and from Adhan's output**, not from Aladhan alone.
3. **Moonsighting Committee can be offered**. We had left it out because Aladhan's version looked unreliable. Adhan's version matches the committee's own table.
4. Adhan has **no Maghrib angle**, so Tehran and Jafari (Maghrib at 4.5 and 4 degrees) need a small change to the sun calculation. That is one of the reasons for the verdict to port the code instead of depending on it.

## Run it again

All paths from the repo root. The Gradle run uses our wrapper and needs no installation, the Python scripts run with `uv run`. The folder has its own `out/` (ignored by git) for everything they produce.

```bash
./gradlew -p Code/Development/Prayer_Check run -q --console=plain > Code/Development/Prayer_Check/out/adhan_out.txt
uv run Code/Development/Prayer_Check/fetch_aladhan.py      # about 480 requests, 4 minutes
uv run Code/Development/Prayer_Check/compare.py            # all methods and places
uv run Code/Development/Prayer_Check/compare2.py           # low latitudes per prayer, high latitudes with the default rule
./gradlew -p Code/Development/Prayer_Check run -q --console=plain --args=highlat > Code/Development/Prayer_Check/out/highlat_out.txt
uv run Code/Development/Prayer_Check/highlat_compare.py    # the three rules, four cities
uv run Code/Development/Prayer_Check/published_cases.py
./gradlew -p Code/Development/Prayer_Check run -q --console=plain --args=published > Code/Development/Prayer_Check/out/published_out.txt
uv run Code/Development/Prayer_Check/published_compare.py  # against the official timetables
```

## Our port against Adhan (2026-10-11)

Our `core/prayer` (Adhan's calculation taken over, [why](../../../Decisions/prayer_And_Calendar_Code.md)) is compared with Adhan's own code **to the second**, not to the minute, so the table above holds for it as it is. The harness compiles both side by side (`Code/Development/Prayer_Check/src/main/kotlin/Equivalence.kt`) and runs every day of 2026 and of 2028 (a leap year) at 24 places from the equator to 78 degrees north (including both sides of the date line, Tromso, Longyearbyen and Anadyr), with all twelve methods, both madhabs, the three high latitude rules and the default, every shafaq of the Moonsighting method, rounding to the minute and not at all, and the night times and the Qibla on every 30th day.

**Result: 5,894,784 combinations, 361,146 of them stopped by both (the sun does not rise or set, or two times fall together), 0 differences.** The only change in behaviour is the message: Adhan throws an empty `IllegalStateException`, we say the day, the place, the method and what failed.

```bash
./gradlew -p Code/Development/Prayer_Check run -q --console=plain --args=equivalence    # about 3 minutes, prints the counts and the first 20 differences
./gradlew -p Code/Development/Prayer_Check run -q --console=plain --args=golden         # the lines of the regression grid in commonTest (PrayerTimesGoldenTest)
```

The regression grid in our tests (`PrayerTimesGoldenTest`, 31 cases that reach every branch) is the output of Adhan's code, which is MIT licensed and so may be kept in our repo. What is **not** in our repo is Adhan's test data of official timetables: that repository states no licence for it, so it stays on the machine until Batoul Apps say yes (draft of the letter (Quran_Resources, `Project_Manag/Docs/External/Communication/Drafts/batoul_Apps_Adhan.md`)). Our own official fixtures are an open task of [Prayer time libraries](linker_Azan_Libraries.md).
