# Decision: code for the prayer times and the Islamic calendar

**Status (2026-10-11):** settled as a working rule, the owner may overrule. The owner asked to search for libraries before building Azan and the calendar, and to use the math where no library fits. The evidence is in [Libraries for the prayer times and the calendar](../Investigation/Libraries/linker_Libraries.md); this page is the standing answer so nobody has to repeat it.

## What we do

| Need | We use | We do not use |
| --- | --- | --- |
| The prayer times (sun, Fajr to Isha, Asr, high latitude rules) | **Adhan's calculation taken over into our own `core/prayer`** (MIT, notice kept in every file, credit on the credits page, plain thank you), on our own `CalendarDay`, with the Maghrib angle, the Ramadan rule of Makkah and descriptive errors added by us | the `adhan2` package as a dependency (pre-1.0, kotlinx-datetime, no Android target of its own, no Maghrib angle), any prayer time library we found otherwise (copies with unclear licences, LGPL, AGPL, no repository), any online service in the app |
| The tabular Islamic calendars | **our own arithmetic** in `core/calendar` | a library |
| Umm al-Qura | **a table of the month starts of 1420 to 1450 AH**, the range two independent sources agree on, with its source and date in the file; years outside it are answered and **marked as not confirmed**. The math for it is an open test ([Calendar libraries](../Investigation/Libraries/Calendar/linker_Calendar_Libraries.md)) | HijrahDateTime (alpha, one calendar, a second time model), the platform calendars (three data sets), any widget or date picker library (our design is our own) |
| JavaScript, Rust or Swift libraries | **witnesses only**, to check our port | embedding them: QuickJS, UniFFI with Gobley (a second toolchain for a few thousand lines of math) |
| Aladhan, the online API | **a test reference** on the machine of the developer | the app: it would send the reader's place and prayer times must work without a network |

## Why, in a few lines

- Adhan is right: same minute as Aladhan with the same angles from Jakarta to Oslo, equal to the Moonsighting Committee's own London table and to Makkah's table, and within the rounding of five more official timetables ([Accuracy test](../Investigation/Libraries/Azan/accuracy_Test.md)). Where it differs from Aladhan the differences are named choices.
- Taking the code over costs the maintenance of 1,508 lines and gives one time model, no desugaring at minSdk 24, the methods Adhan cannot express (Tehran and Jafari need a Maghrib angle) and the **hard errors with a message** our rules ask for (at 69.6 degrees north in midsummer Adhan throws without a message and Aladhan answers with times that cannot be right).
- The Umm al-Qura calendar is data, not a formula we have. Two independent tables agree in all 372 months of 1420 to 1450 AH and disagree before (57 percent of the months) and after (35 percent), so that is the range we can say is reliable ([Data provenance](../Investigation/Libraries/Calendar/data_Provenance.md)).

## Rules that follow

1. **Licences.** Code under MIT or Apache-2.0 may be taken over with its notice and a credit. Code under LGPL, AGPL, GPL, "proprietary" or with **no licence** is never copied, only read. Test data without a licence (Adhan's official timetables) is read from the clone and never put into our repo until the owner of it says yes.
2. **Defaults are decisions.** Where the big implementations default differently (the high latitude rule above 48 degrees) the reader sees a setting with a short and a hidden long explanation, and the default is the owner's call ([Owner checks](../../Live_Working/Owner_Checks/to_Decide.md)).
3. **Tests come from official sources and from the library we took over**, never from Aladhan alone, and the grid of the investigation is run again on our code.
4. **No silent fallback at the poles or outside the table.** A day the sun does not rise or set gets a descriptive error and a named choice for the reader. A Hijri year outside 1420 to 1450 is shown and marked.
5. **A new library for these topics** goes through the checklist of [UI helpers](ui_Helpers.md) first (licence, state, GitHub issues, what it costs on both platforms, what it replaces).
