# Umm al-Qura data: where it comes from and how far it can be trusted

*Checked on 2026-10-11. Whatever library or code we use, the Umm al-Qura calendar is **a table of month starts**, not a formula. So the question is not "which library" but "which table, from whom, and for which years". The scripts are in [Code/Development/Calendar_Check](../../../../../Code/Development/Calendar_Check) and run again with one command each.*

## The finding

| Years (AH) | Gregorian | What the two independent tables say |
| --- | --- | --- |
| 1343 to 1419 | 1924 to 1999 | **They disagree in 529 of 924 months** (57 percent), by one day mostly. The calendar followed other rules before 1420 and the tables came from different records. Not for us. |
| **1420 to 1450** | **17 April 1999 to 13 May 2029** | **They agree in all 372 months.** Aladhan's conversion agrees as well (checked in both directions in the earlier segment). **This is the range the app states as reliable.** |
| 1451 to 1500 | 2029 to 2077 | They disagree in 211 of 600 months (35 percent), always by one day, from Rabi al-Akhir 1451 on. These are **projections**, and the two projections differ. |
| 1501 to 1600 | 2077 to 2174 | One table only (the JDK's), no second source to check it against. Also projection. |

So for the days that matter to a reader today, the table is solid. Outside 1420 to 1450 the app shows what the table says **and says that it is not confirmed** (see [Calendar](../../../Calendar/calculations.md)). A year of the tabular calendar is always available as the plain rule.

## Who holds the tables

| Table | Years | Where it comes from | Who uses it |
| --- | --- | --- | --- |
| **The JDK's** (`hijrah-config-islamic-umalqura.properties` inside OpenJDK, the data of `java.time.chrono.HijrahChronology`) | 1300 to 1600 | OpenJDK, file under the GPL 2 with the Classpath exception. We produced our copy by **running** `HijrahChronology` ([Gen.java](../../../../../Code/Development/Calendar_Check/Gen.java)): 301 years, the calendar type `islamic-umalqura`. | HijrahDateTime (identical in all 301 years, checked by script), ummalqura-calendar by msarhan (README: "derived from Java 8"), rsktash's prayer-times (its source says so), Android's own `java.time` |
| **hijridate's** (Python package, MIT, 85 stars) | 1343 to 1500 | its README: "archived Umm al-Qura newspaper publications and comparative calendar data from King Abdulaziz City for Science and Technology (KACST)", with fixtures of the official website and of newspaper issues | SonicMuslimCalendar carries the same numbers (1356 to 1500) |
| **Aladhan's** conversion | a few centuries, no table shown | the API, both directions (`calendarMethod=UAQ`) | our own earlier check |
| **The original**: KACST's Umm al-Qura site (`ummulqura.org.sa`) | published years | the maker of the calendar | none of the above reads it live |

## Two honest points

1. **The licence of our data.** The numbers are facts about the calendar (which day a month starts), and the JDK file is only one way they reached us, but we did not choose to carry GPL text, we carry 301 numbers. Still the **original provider is KACST** and the owner's decision (2026-10-11) is to talk to the originals. So we asked KACST on 2026-11-28 whether we may use the calendar and whether there is an official table of its months (letters (Quran_Resources, `Project_Manag/Docs/External/Communication/linker_Communication.md`)). Until they answer the app carries only what two independent sources agree on, which is the 1420 to 1450 range, and the rest is marked as unconfirmed. This is **not legal advice**, it is how we keep the app safe.
2. **One day is a human thing.** Saudi Arabia's civil calendar and the sighting of the moon in the reader's own country can differ by one or two days (Ramadan, the two Eids). The reader's own adjustment of up to two days and the choice of the way of counting are the answer ([Calendar features](../../../Calendar/features.md)). Libraries that ship a "Pakistan calendar" (HijriCalendar by muazdev26) do it as a list of committee decisions; we have no such list and we will not invent one.

## Run it again

```bash
cd Code/Development/Calendar_Check
java Gen.java > out/uaq_table.txt        # JDK 11 or newer, prints the table of this JDK
uv run compare_tables.py                  # needs gh (reads hijridate from GitHub) and Repos/HijrahDateTime
uv run to_kotlin.py                       # writes core/calendar/count/UmmAlQuraTable.kt from out/uaq_table.txt
uv run fetch_aladhan_hijri.py UAQ         # Aladhan's conversion of every day 1999-04 to 2029-06 (needs the network, a few minutes)
uv run fetch_aladhan_hijri.py MATHEMATICAL  # and of every third year 1950 to 2090 for the tabular count
node icu_hijri.js islamic-civil out/aladhan_MATHEMATICAL.txt out/icu_islamic-civil.txt     # ICU, no network; also islamic-tbla and islamic-umalqura
uv run make_fixture.py                    # writes the test fixture HijriWitnessFixture.kt, stops if the witnesses disagree
```

The first line printed is the range the JDK reports, so a JDK that changes its data is noticed at once.
