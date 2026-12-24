# Calendar: calculations

The ways of counting and the data behind each. Sources were read on 2026-10-11.

## The counts

| Count | What it is | Data | Range we state |
| --- | --- | --- | --- |
| **Umm al-Qura** | The calendar used in Saudi Arabia for administrative dates, from astronomical rules (since 1423 AH: the conjunction before sunset and the moonset after sunset at Makkah, [Wikipedia, Islamic calendar](https://en.wikipedia.org/wiki/Islamic_calendar), read 2026-10-11). Months are 29 or 30 days by a table. | A table of 12 month lengths and the first day of each year, **generated from OpenJDK 24's `HijrahChronology` ("islamic-umalqura", years 1300 to 1600)** with `Gen.java` and recorded with its source | **1420 to 1450 AH**, see below |
| **Tabular, civil** | A fixed rule: a 30-year cycle with 11 leap years of 355 days and 19 years of 354 days, epoch Friday 16 July 622 (Julian). Accurate in the long run to about a day in 2,500 years, but it can differ from the sighted months by up to two days (Wikipedia, read 2026-10-11). | The rule, in code. The pattern of the leap years in the cycle is checked against an independent conversion before it is trusted | any year |
| **Tabular, astronomical** | The same rule with the epoch a day earlier (Thursday 15 July 622). The page we read does not mention it, so we checked it against an independent conversion before offering it: **ICU's `islamic-tbla` gives the same date on all 17,167 days we compared** (Aladhan has no such count) | The rule | any year |

## Where two sources agree and where they do not

Checked 2026-10-11: every first day of a month from 1400 to 1470 AH, compared between the OpenJDK table and the conversion of the Aladhan API (`calendarMethod=UAQ`). They **agree on every one of the 372 months from 1420 to 1450 AH** (17 April 1999 to 13 May 2029) and **disagree by one day in many months before 1420 and after 1450** (the criteria of the table before 1420 were different, and after 1450 each source projects ahead). So the app states Umm al-Qura only for **1420 to 1450 AH**. Outside it the page says so ("the Umm al-Qura tables the app can check cover 1420 to 1450") and the reader may use the tabular count, which has no end. The range is looked at again every year, and before 2029 it is extended with new data.

**A third table, checked the same day** ([Data provenance](../Investigation/Libraries/Calendar/data_Provenance.md)): the one built from archived Umm al-Qura publications and KACST's comparative data (the Python package hijridate, MIT) is identical to the OpenJDK table in all 372 months of 1420 to 1450 AH, differs in 57 percent of the months before 1420 and in 35 percent from Rabi al-Akhir 1451 on. The table inside HijrahDateTime is identical to the JDK's in all 301 years, so it is not a second witness, only a copy. The original maker is KACST, so we asked them on 2026-11-28 (letters (Quran_Resources, `Project_Manag/Docs/External/Communication/linker_Communication.md`)). **The math route** (the rule of the conjunction and the moonset above, computed with Meeus's formulas, tested against the 372 months) is an open task on the [libraries page](../Investigation/Libraries/Calendar/linker_Calendar_Libraries.md); if it reproduces them exactly the rule replaces the table.

## The reader's adjustment

Plus or minus up to two days, kept in the settings. It moves the Hijri date for the day the reader has, never the Gregorian date, and it is named wherever a date is shown ("with your adjustment of -1 day"). It is the answer to moon sighting: a country that begins Ramadan a day after the table is one tap away. **The sign is Aladhan's:** with +1 the Hijri date of today is the one the count gives for tomorrow, so a country that begins the month a day *after* the table needs **-1**. The screen says it in words, not in signs, when it is built.

## How it is built

The code is `core/calendar` ([features](features.md)); every file is ours, nothing is taken over.

| File | What it holds |
| --- | --- |
| `HijriDate.kt` | A year, a month and a day (month 1 to 12, day 1 to 30, a date that cannot exist is a hard error), the twelve month names |
| `UmmAlQuraTable.kt` | **Generated data**: the first day of each of the years 1300 to 1600 AH as an epoch day and the length of each month as a bit (30 or 29), made by `Code/Development/Calendar_Check/to_kotlin.py` from the OpenJDK table (`Gen.java`) |
| `UmmAlQuraCount.kt` | The lookup in both directions; a year outside 1300 to 1600 stops with a message that names the range |
| `TabularCount.kt` | The 30 year rule of Reingold and Dershowitz, *Calendrical Calculations*, in two epochs; no end in either direction (the day before the epoch is a hard error) |
| `HijriConverter.kt` | Gregorian to Hijri and back in the count the reader chose with the adjustment; the answer says whether it is **confirmed** (an Umm al-Qura year is confirmed only inside 1420 to 1450 AH; the tabular counts are exact to their rule); `canAnswer` says before the conversion whether the count has the day, and the years the pages open (Umm al-Qura 1300 to 1600 AH, the tabular counts 1 to 3000 AH, a limit of the pages and not of the rule) |
| `SpecialDays.kt` | The days of [Special days](special_Days.md) as data (a day of a month, one of several days the sources give, a stretch, the last Friday of a month) and the Gregorian days of any Hijri year |
| `CalendarSettings.kt`, `CalendarNames.kt` | The reader's choices (the count, the adjustment, the first day of the week) and the name of the count with its adjustment, said wherever a date is shown |
| `MonthGrid.kt` | A Hijri month in weeks for the page, with the Gregorian days and whether each is confirmed; the months the count can show (`canShow`, `hasPrevious`, `hasNext`) |
| `SpecialDayDates.kt` | The special days laid on a year, on the days that are coming, and on a month; the time left (`DayTiming`) |

**One decision of ours.** A day inside the table but outside 1420 to 1450 is answered and marked *not confirmed*; a day beyond the table (before 1300 or after 1600 AH) is refused with the range in the message, and the reader is told to use a tabular count.

## The three witnesses

All were compared on 2026-10-11 (`Code/Development/Calendar_Check`, `make_fixture.py` stops if any of these disagree):

| Count | Aladhan | ICU (Node's own `Intl`, ICU 78.3, no network) | Result |
| --- | --- | --- | --- |
| Tabular, civil | `MATHEMATICAL` | `islamic-civil` | **identical on all 17,167 days** (every third year from 1950 to 2090); our formulas equal them on every one of those days (checked once with the same formulas in Python), and the Kotlin tests on the days the fixture keeps |
| Tabular, astronomical | none | `islamic-tbla` | one day further into the count than the civil on every day; our formulas equal it on all 17,167 days, the Kotlin tests on the days the fixture keeps |
| Umm al-Qura | `UAQ` | `islamic-umalqura` | **identical on all 10,985 days of 1420 to 1450 AH**; Aladhan and ICU differ only on the last 16 days of 1419 (1 to 16 April 1999) and agree on the 48 days after 1450 that we read (to 30 June 2029) |

ICU is a second *tool*, not shown to be a second *origin* for Umm al-Qura: we did not read where its table comes from, so it adds confidence about our code and not about the data.

## How it is tested

The conversion is tested in both directions against dates from independent witnesses (Aladhan and ICU), saved as a fixture (`HijriWitnessFixture`, made by `make_fixture.py`; it holds the first day of every Hijri month, the first day of every Gregorian month and the ends of each window, **numbers only**), and against the code's own rules: a year of 354 or 355 days, 29 or 30 days a month, the chain of years without gaps, a round trip over every day of the Umm al-Qura table (1300 to 1600 AH) and of the tabular counts from year 1 to 4000 CE, the 11 leap years of a cycle, the epochs on a Friday and a Thursday, the adjustment in both directions and the hard errors with their messages. The days that matter are tested against the same fixture (`SpecialDaysTest`).
