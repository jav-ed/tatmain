# Islamic calendar libraries: every candidate

*Searched on 2026-10-11 the same way as the [prayer time libraries](../Azan/candidates.md): `gh search repos` (hijri, umalqura, islamic calendar, in several languages), klibs.io pages, Maven Central metadata, the Awesome-Muslims list. Cloned shallow and read: HijrahDateTime, HijriCalendar, hijri-date-picker, SonicMuslimCalendar, ummalqura-calendar ([list](../../../Setup/repos_List.md)).*

## What a calendar needs from a library

Three kinds of work hide under the word calendar, and libraries cover them very differently:

1. **Conversion by arithmetic**: the tabular Islamic calendar (the 30 year cycle, two variants), day to day. Pure math, about a hundred lines, no data.
2. **Conversion by table**: Umm al-Qura, where the month starts are published, not computed. Data, see [Data provenance](data_Provenance.md).
3. **Everything around it**: month names in many languages, formatting, a month grid, a date picker, the days that matter. This is where our own design and our own words come in.

## The candidates

| Candidate | Licence | State | What it is | Verdict |
| --- | --- | --- | --- | --- |
| **HijrahDateTime** ([abdulrahman-b0](https://github.com/abdulrahman-b0/HijrahDateTime), `com.abdulrahman-b.hijrahdatetime`) | MIT | 4 stars, version **2.0.0-alpha07** (2026-06-27), Kotlin 2.4.0 | Kotlin Multiplatform, core types (date, date and time, year-month, month), arithmetic, a formatting DSL, serialization, ranges, Material 3 pickers. **Umm al-Qura only**, table 1300 to 1600 AH, identical to the JDK's in all 301 years (checked). Needs kotlinx-datetime and Android API 26 (we have 24). Targets JVM, Android, iOS (arm64 and simulator), macOS. | **Not as a dependency**: alpha, no tabular calendar, no day adjustment, a second time model. Its table is a useful **second witness** for the data |
| HijriCalendar ([muazdev26](https://github.com/muazdev26/HijriCalendar), JitPack) | MIT | 5 stars, 2.1.1, pushed the day we looked | a Compose calendar widget on top of HijrahDateTime, plus a "Pakistan calendar" as a list of committee decisions (data of 1440 to 1442 from a third party, one month the author saw himself) and nine special days in English and Urdu | **Drop.** Its look is its own, our design is our own (PRODUCT.md, DESIGN.md), and its comments make claims about Pakistan and about Umm al-Qura that we could not verify and do not repeat |
| hijri-date-picker ([helmy2](https://github.com/Helmy2/hijri-date-picker)) | Apache-2.0 | 1 star, 0.0.2, last push 2025-10-29 | a Material 3 date picker for Compose Multiplatform | **Drop** (a Material look, one star, we need a converter and a month view designed for the app) |
| SonicMuslimCalendar ([orbitalsonic](https://github.com/orbitalsonic/SonicMuslimCalendar), JitPack) | **none** | 1 star, Android and JVM only | Umm al-Qura from a table of 1356 to 1500 AH, 25 locales, an offset of up to three days | **Drop** (no licence) |
| ummalqura-calendar ([msarhan](https://github.com/msarhan/ummalqura-calendar)) | MIT | 171 stars, last push 2023-04, Java | a `java.util.Calendar` for Umm al-Qura, "derived from Java 8 HijrahChronology" (its own README), valid 1300 to 1600 AH | **Drop** (Java only, a copy of the JDK data) |
| Time4J ([MenoData](https://github.com/MenoData/Time4J)) | **LGPL-2.1** | 474 stars, pushed 2024-02 | a large Java date and time library with many calendars (the Hijri one among them) and sun and moon astronomy | **Drop** (Java, LGPL, large) |
| The platform's own calendars | JDK: GPL 2 with the Classpath exception; Android: Apache; Apple: system | built in | JVM: `java.time.chrono.HijrahChronology` (Umm al-Qura, 1300 to 1600 AH, **read by running JDK 24**); Android: the same from API 26 and `android.icu.util.IslamicCalendar` from API 24 (range not verified); iOS: `NSCalendar` Islamic Umm al-Qura (not verified, no Mac) | **Not for the shared code.** Three different implementations behind `expect` and `actual`, three data sets that can change with the system, and no tabular calendar identical everywhere. A month that differs between a phone and the next is a bug we cannot fix |
| hijridate ([dralshehri](https://github.com/dralshehri/hijridate), Python, MIT) | MIT | 85 stars, pushed 2026-08 | month starts of 1343 to 1500 AH from archived publications and KACST data, with fixtures | **Not code for us, a witness for the data** (the second independent table in [Data provenance](data_Provenance.md)) |
| rsktash's prayer-times, Hijri part | MIT in the POM | no repository | the JDK table in a converter | **Drop** (see [Prayer time candidates](../Azan/candidates.md)) |
| Tyme and others in Chinese, Java, Rust and Swift ([6tail](https://github.com/6tail)) | MIT | very active | lunar and many other calendars, the Hijri one among them | **Drop** (not Kotlin, far more than we need) |

## Ways to do it

| Way | Pros | Cons |
| --- | --- | --- |
| **A. A dependency (HijrahDateTime)** | formatting and ranges for free | alpha, a second time model, Android API 26, only Umm al-Qura, nothing for the tabular calendars or the day adjustment |
| **B. Our own code in `core/calendar`: tabular calendars by arithmetic, Umm al-Qura by a table of 301 small numbers, the days that matter as data** | one time model (`CalendarDay`), three ways of counting under one interface, the reader's adjustment, tested against two independent tables, no dependency, about 300 lines in total | we write and keep it, month names and formats are ours (they are anyway, in the app's own voice) |
| C. Platform calendars behind `expect` and `actual` | no table of ours | three implementations, three data sets, no tabular calendar, unverified ranges |
| **D. The math for Umm al-Qura too** | no table at all, years beyond 1450 follow from the rule, and the question of whose data we carry goes away | it must **reproduce the 372 months of 1420 to 1450 AH exactly** before we trust it, and it needs the moon's position (Meeus's chapters on the moon and the new moon, the same book Adhan uses for the sun). The rule that KACST follows has to be read from its own pages, not from memory. See the tasks |

## The verdict

**B now, D as a check and maybe later as the replacement of the table.** The owner's thought (2026-10-11): if no library fits, "we can use the math". For the tabular calendars that is exactly right and it is what we do. For Umm al-Qura we carry the table of 1420 to 1450 AH that two sources agree on, and test whether the math can reproduce it; if it does, the table becomes a test fixture and the code computes the rest.

The standing rule is in [Prayer and calendar code](../../../Decisions/prayer_And_Calendar_Code.md), the tasks are on the [linker](linker_Calendar_Libraries.md).
