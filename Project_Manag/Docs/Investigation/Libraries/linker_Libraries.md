# Libraries for the prayer times and the calendar

*Asked by the owner on 2026-10-11 (places added the same day): before we build Azan and the Islamic calendar, search properly for libraries (the `kotlin-multiplatform-libraries-expert` skill, `gh`, cloned repos, other languages too), and write the outcomes here. Done the same day, by the agent itself (no sub-agents).*

## The answer in one table

| Question | Answer | Page |
| --- | --- | --- |
| Prayer times: is there a library, and is it right? | **Yes: Adhan (Batoul Apps, MIT).** Same angles, same minute as Aladhan from Jakarta to Oslo; equal to the Moonsighting Committee's own London table and to Makkah's table. **We take its code over** into `core/prayer` instead of depending on it: one time model, the Maghrib angle for Tehran and Jafari, descriptive errors, the Ramadan rule of Makkah. | [Prayer time libraries](Azan/linker_Azan_Libraries.md) |
| Calendar: is there a library? | **No one worth adding** (nine read). The tabular calendars are arithmetic and we write them. Umm al-Qura is a table of month starts: **1420 to 1450 AH is identical in two independent sources** and is what the app states as reliable. | [Islamic calendar libraries](Calendar/linker_Calendar_Libraries.md) |
| Can we use the math instead of a library? | **Yes, and that is the plan**: Adhan is Meeus's solar formulas written down and tested; the tabular calendars are arithmetic; Umm al-Qura by math is a task to test (it must reproduce 372 months exactly first). | [Calendar candidates](Calendar/candidates.md) |
| Places: a library for the device's place, data for the cities of the world? | **Our own locator of under 100 lines per platform** (the best library, Compass, declares the exact-location permission, which we refuse) and **GeoNames cities15000 inside the app** (34,145 places, 0.58 MB deflated; no API, no download by the reader). | [Place libraries and place data](Places/linker_Places_Libraries.md) |
| JavaScript, Rust, Swift libraries? | Not included (a second toolchain for a few thousand lines of math, and iOS builds need a Mac). Used as **witnesses** to check our port. | [Other languages](other_Languages.md) |

The standing rule that comes out of it is [Prayer and calendar code](../../Decisions/prayer_And_Calendar_Code.md).

## Pages

- [Prayer time libraries](Azan/linker_Azan_Libraries.md): the verdict, with [candidates](Azan/candidates.md) (every library and app found, five ways to use the best one) and the [accuracy test](Azan/accuracy_Test.md) (88,320 prayer times against Aladhan, the three high latitude rules, three official timetables).
- [Islamic calendar libraries](Calendar/linker_Calendar_Libraries.md): the verdict, with [candidates](Calendar/candidates.md) and [data provenance](Calendar/data_Provenance.md) (three Umm al-Qura tables compared month by month, the trusted range, the letter to KACST).
- [Place libraries and place data](Places/linker_Places_Libraries.md): location libraries read (Compass, moko-geo, klocation) with why none is added, the GeoNames and Natural Earth files measured, what the data needed to be kept clean, and the tasks.
- [Movement libraries of the home](home_Movement_Libraries.md): snowfall, weather and particle libraries for Compose read on 2026-11-04 (five found, the best has 5 stars or is Android only) and why the movements of the home picture are drawn by our own code.
- [Widget libraries](Widgets/linker_Widget_Libraries.md): every library found for home screen widgets (Jetpack Glance, RemoteViews, WARP and WidgetBridge for Kotlin Multiplatform, WidgetKit on iOS), the options for us, what Glance costs in the APK, and Namaz Vakti (2026-12-19).
- [Other languages](other_Languages.md): JavaScript, Rust and Swift libraries and the bridges (QuickJS, UniFFI with Gobley), why none is included and how they serve as witnesses.

An app found while looking for a library (Namaz Vakti, Al-Azan) is checked against the bar of Open source (Quran_Resources, `Project_Manag/Docs/External/Open_Source/linker_Open_Source.md`) and listed there if it passes; the libraries themselves stay here.

## How this was done

`gh search repos` with short keywords in Kotlin, Java, Swift, Rust, Go and C++ (the search treats several words as all required, so single words find more); klibs.io package pages (the skill prefers its MCP server, we do not use MCP, see [the app-skills override map](../../Setup/App_Skills/linker_App_Skills.md)) and Maven Central's `maven-metadata.xml` for versions and dates; the Awesome-Muslims list for what we missed; nine repos cloned shallow into `Repos/` ([list](../../Setup/repos_List.md)) and read, one (a 220 MB app) read through `gh api`. Every number in the evidence pages was produced by a script that is in the repo and runs again: `Code/Development/Prayer_Check` and `Code/Development/Calendar_Check`. The Gradle run used our own wrapper and one extra download (kotlinx-datetime 0.8.0 from Maven Central) for a scratch project that is not part of the app.

## Tasks

The tasks live in the two sub-folders (each page ends with its own list) so each stays next to its evidence. The shared ones:

- [ ] When the Azan and Calendar tasks start, **first** take over the code as the verdicts say, then repeat the checks on our code and write the result next to the old one.
- [ ] Send the letters (Batoul Apps, KACST) once the owner has read the drafts: Permissions (Quran_Resources, `Project_Manag/Docs/External/Permissions/linker_Permissions.md`).
