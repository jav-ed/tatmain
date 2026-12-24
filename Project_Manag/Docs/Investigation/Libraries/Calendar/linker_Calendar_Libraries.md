# Islamic calendar libraries

*Asked by the owner on 2026-10-11 (search for libraries first, clone and read, write the outcome here; and if no library fits, the math will do). Done the same day. The feature itself is in [Calendar](../../../Calendar/linker_Calendar.md), the standing rule is [Prayer and calendar code](../../../Decisions/prayer_And_Calendar_Code.md).*

## The answer

| Question | Answer |
| --- | --- |
| Is there a library we should add? | **No.** Nine were read. The only Kotlin Multiplatform one with real conversion code (HijrahDateTime) is alpha, covers only Umm al-Qura and brings a second time model. The rest are widgets, Java only, unlicensed or copies of the JDK data. [Candidates](candidates.md). |
| Then do we use the math? | **Yes, for what is math**: the tabular calendars (civil and astronomical epoch) are arithmetic, written by us in `core/calendar` and tested. **Umm al-Qura is data** (a table of month starts), and we carry the range that two independent sources agree on. [Data provenance](data_Provenance.md). |
| How far can the Umm al-Qura table be trusted? | **1 Muharram 1420 to the end of 1450 AH (17 April 1999 to 13 May 2029): all 372 months are identical** in the JDK's table and in the one built from archived Umm al-Qura publications and KACST data, and Aladhan agrees. Before 1420 they disagree in 57 percent of the months, after 1450 in 35 percent. |
| Where does the JDK table come from, and may we keep it? | From OpenJDK's data file (GPL with the Classpath exception), which every library we found reuses; the original maker is KACST. We carry **numbers, not their code**, and we asked KACST directly on 2026-11-28 (letters (Quran_Resources, `Project_Manag/Docs/External/Communication/linker_Communication.md`)). |
| Platform calendars? | Not for the shared code: three implementations, three data sets, no tabular calendar. |
| And a date picker or month grid library? | No: the look of the app is its own ([DESIGN.md](../../../../../DESIGN.md)); the two Material pickers found are not our design. |

## Pages

- [Candidates](candidates.md): every library and platform calendar found with licence, state and verdict, what a calendar really needs, and the four ways compared (dependency, our own code, platform calendars, the math for Umm al-Qura too).
- [Data provenance](data_Provenance.md): the three tables (JDK, hijridate, Aladhan) compared month by month, the range the app can state, the licence and the letter to KACST, and the commands to repeat it (`Code/Development/Calendar_Check`).

## Tasks of this folder

Written here and nowhere else, the task lists link to this page (owner, 2026-10-11).

- [x] Search GitHub, klibs.io and Maven Central, clone and read the candidates (2026-10-11).
- [x] Compare the JDK table with HijrahDateTime's and with hijridate's, month by month (2026-10-11).
- [x] **`core/calendar`** (2026-10-11): the Umm al-Qura table (all 301 years of the JDK, 1300 to 1600 AH, with 1420 to 1450 marked as confirmed), the two tabular variants as arithmetic, the reader's adjustment of up to two days, all on our `CalendarDay`. Years inside the table but outside 1420 to 1450 are answered and **marked as not confirmed**; years beyond the table are a hard error with the range in the message. How it is built and tested: [Calendar, calculations](../../../Calendar/calculations.md). The words of every explanation in the natural voice are written with the screens.
- [ ] **The math route for Umm al-Qura (owner's idea, 2026-10-11):** read KACST's own description of the rule (its site, not memory), write the new moon and the moonset of Makkah from Meeus's formulas, and test it against the 372 months. If it reproduces them exactly, the rule replaces the table (the table stays as a test) and years after 1450 follow from the rule. If it does not, we keep the table and write down why.
- [x] **Letter to KACST:** sent 2026-11-28, no answer yet: letters (Quran_Resources, `Project_Manag/Docs/External/Communication/linker_Communication.md`).
- [ ] **Verify the platform claims we left open**: the range of Android's `IslamicCalendar` for Umm al-Qura and of Apple's calendar. Only if we ever want a platform calendar as a third witness; not blocking.
- [x] **Tests of the days that matter** (2026-10-11, `SpecialDaysTest`): the dates are the source's, a date that sources give in several ways is kept as all of them, so nothing disputed is stated as if it were fact (see [Special days](../../../Calendar/special_Days.md)).
