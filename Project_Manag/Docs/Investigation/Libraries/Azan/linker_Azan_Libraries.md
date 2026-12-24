# Prayer time libraries

*Asked by the owner on 2026-10-11: before we build the prayer times, do a proper search for libraries, use `gh`, clone the repos, and write the outcome here. Done the same day. The feature itself is in [Azan](../../../Azan/linker_Azan.md), the standing rule that comes out of this is [Prayer and calendar code](../../../Decisions/prayer_And_Calendar_Code.md).*

## The answer

| Question | Answer |
| --- | --- |
| Is there a good library? | **Yes: Adhan** (MIT, by Batoul Apps), written in Kotlin Multiplatform, 1,508 lines, pre-1.0. Other libraries we found are copies of it. |
| Is it accurate? | **Yes, proven.** Same angles give the same minute as Aladhan from Jakarta to Oslo, and against seven official timetables it is within the rounding of those tables (equal to the Moonsighting Committee's London table and Makkah's table on every prayer). Details: [Accuracy test](accuracy_Test.md). |
| Do we add it as a dependency? | **No, we take the code over** into our own `core/prayer` (MIT notice kept, credit given). Reasons: one time model (our own `CalendarDay`, no kotlinx-datetime and no desugaring at minSdk 24), it lacks the Maghrib angle that Tehran and Jafari need, its error at the poles has no message (our rule is descriptive errors), the Ramadan rule of Makkah has no place to live, and it is pre-1.0 with one maintainer. Pros and cons of each way: [Candidates](candidates.md). |
| What about libraries in JavaScript, Rust or Swift? | Not worth including, but good to **cross-check against**: [Other languages](../other_Languages.md). |
| What does the test change in our plans? | Moonsighting Committee **can be offered** (Adhan's version equals the committee's own table). The reader sees the **high latitude rule** as a setting because the two big implementations default differently (London in June: 68 minutes apart). Makkah's Isha in Ramadan stays our own rule through the calendar. |

## Pages

- [Candidates](candidates.md): every library and app found, with licence, state, what it is and the verdict; the five ways to use the best one, compared.
- [Accuracy test](accuracy_Test.md): 88,320 prayer times of Adhan against Aladhan, the high latitude rules, and three official timetables, with the table of every difference and its cause, and the commands to run it again (the harness is in `Code/Development/Prayer_Check`).

## Tasks of this folder

Written here and nowhere else, the task lists link to this page (owner, 2026-10-11).

- [x] Search GitHub, klibs.io and Maven Central, clone and read the candidates (2026-10-11).
- [x] Test Adhan against Aladhan and against official timetables (2026-10-11).
- [x] **Take the code over** into `shared/.../core/prayer` when the Azan task starts: same file names as upstream, header on every file naming the origin, commit and licence, **our** `CalendarDay` instead of kotlinx-datetime, a descriptive message on every error, Maghrib angle for Tehran and Jafari, the Makkah Ramadan rule, our methods as a data table with the source of each number. Credit on the credits page and the MIT text where we keep licence texts. **Done 2026-10-11:** `shared/.../core/prayer` (model, solar, PrayerTimes, SunnahTimes, Qibla), our `core/time/CalendarDay`, the notice in `AdhanLicense` shown on the credits page, a message on every error, the Maghrib angle in `CalculationParameters` and the whole table of 23 methods (Tehran and Jafari included, checked against Aladhan, [Calculation methods](../../../Azan/Prayer_Times/calculation_Methods.md)), 4-space indentation; the Makkah Ramadan rule waits for the calendar (Z11).
- [ ] **Letter to Batoul Apps** (owner sends): thanks, tell them we took the code over under the MIT licence, ask whether we may keep the official timetables of their test data in our repo (that repository has **no licence**, so until they say yes our tests use our own fixtures). Draft in Permissions (Quran_Resources, `Project_Manag/Docs/External/Communication/Drafts/batoul_Apps_Adhan.md`), row in the register.
- [ ] **Our own fixtures:** the regression grid from Adhan's output is in (`PrayerTimesGoldenTest`, 31 cases, MIT). Still open: official timetables typed from their pages with the page named (a table of facts we read ourselves), so the test also checks against the sky and not only against Adhan.
- [x] **Run the grid again on our port:** done 2026-10-11 in the stronger form, our port against Adhan's own code to the second on 5.9 million combinations, 0 differences ([Accuracy test](accuracy_Test.md#our-port-against-adhan-2026-10-11)).
- [ ] **Asr:** find out whether Adhan or Aladhan is closer to the exact sun (a numeric solve with a published ephemeris), the difference is up to two minutes in March and December. Not urgent.
- [ ] **Morocco and Portugal:** read the ministry's own timetable (Morocco) and the Lisbon community's (Portugal) to settle the 5 minutes of Dhuhr (and of Maghrib for Morocco) that Aladhan adds and our table does not.
- [ ] **Default high latitude rule** (the owner decides when he sees the settings page, [Owner checks](../../../../Live_Working/Owner_Checks/to_Decide.md)).
- [ ] **Polar days:** what the reader sees at 66 degrees and beyond (a named choice, never a silent fallback), written in [Azan](../../../Azan/Prayer_Times/location_And_Privacy.md) before it is built.
