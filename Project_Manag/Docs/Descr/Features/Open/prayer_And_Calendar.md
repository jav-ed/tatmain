# Open features: Prayer and calendar

Prayer calculations, saved places, the month table, Imsak/iftar, the Hijri converter and Android prayer/calendar notices are built. Downloadable adhan recordings, previews and per-prayer playback have shared/Android implementations; their remaining proof is under [Platform and verification](Platform_And_Quality/linker_Platform_And_Quality.md). The [source record](../../../Azan/Adhan/adhan_Voices.md) owns the current catalogue and acceptance. This page holds unfinished functional extensions. Definitions remain in [Azan features](../../../Azan/features.md), [Calendar features](../../../Calendar/features.md) and [Place sources](../../../Azan/Prayer_Times/place_Sources.md).


| ID | Unfinished part | State and dependency |
| --- | --- | --- |
| Z7 | Suggest a time zone for typed coordinates from the nearest bundled city. | Later. Owner questioned its value on 2026-10-26; prioritize reciter listening and adhan voices. [Parked scope](../../../Azan/Prayer_Times/coordinate_Time_Zones.md). |
| Z7 | Name the nearby city after a device location reading. | The [Qibla finder](../../../Azan/Prayer_Times/qibla.md) uses the offline city list for an unnamed saved reading. Other prayer screens remain open. |
| Z7 | Province/state names for cities with the same name. | Waits for the owner's yes to fetch the region data. |
| Z7 / SD6 | Arabic city names. | Waits for the interface-language choice and an approved, licence-checked alternate-name subset. |
| Z3 | The reader's custom calculation angles. | Later; the 23 named methods are built. Custom values need explicit validation and provenance distinct from an authority's method. |
| Z9 | Native iOS heading and physical reference checks. | The [Android compass and shared diagram](../../../Azan/Prayer_Times/qibla.md) are built. Compare headings against known directions on hardware. |
| Z19 | [Lock screen Adhan player](../../../Azan/Adhan/notifications_And_Alarms.md#lock-screen-player) distribution and device checks. | Android implemented. Confirm store eligibility and test the distributed build with full-screen access granted and denied, quiet mode and always-on display. |
| Z19 | Prayer timetable in the notification shade. | Later. Compare a compact daily row with the current prayer highlighted, the live countdown and the prayer widgets. Reuse the schedule and avoid duplicate notifications. |
| Z20 | Approval for public word highlighting. | Android review builds use [signed timing downloads](../../../Azan/Adhan/listening_Player.md#timing-updates). See [word review](../../../Azan/open_Tasks.md#word-by-word) before enabling public use. |
| C6 | A sourced explanation of what each special day means. | Waits for the owner's trusted source. Existing names, dates and source notes are built. [Special days](../../../Calendar/special_Days.md). |
| C10 | Recommended fasting days. | Waits for a scholarly source chosen by the owner. Never make the list from memory. |
| C11 | The Ramadan page: its days and sourced guidance about its nights. | Partly blocked. The dates and Imsak/iftar helpers exist; the religious guidance needs the approved source. |
| C12 | A month-by-month moon-sighting count entered by the reader. | Later; needs rules for recording announcements and conflicts with the common day adjustment. |
| C8 | The Hijri date in the reader header or on a shared card. | Later; only if the owner wants these extra locations. The date elsewhere is built. |

A larger city list depends on readers reporting missing towns. See [platform and verification](Platform_And_Quality/linker_Platform_And_Quality.md) for phone checks and iOS. The [dropped muezzin animation](../../../Azan/Adhan/muezzin_Animation.md) is distinct from the [parked prayer figure animation](../../../Prayer_Figure/cloth_And_Animation.md).
