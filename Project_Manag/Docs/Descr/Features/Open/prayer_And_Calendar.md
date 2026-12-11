# Open features: Prayer and calendar

Prayer calculations, saved places, the month table, Imsak/iftar, the Hijri converter and Android prayer/calendar notices are built. Downloadable adhan recordings, previews and per-prayer playback have shared/Android implementations; their remaining proof is under [Platform and verification](Platform_And_Quality/linker_Platform_And_Quality.md). The [source record](../../../Azan/Adhan/adhan_Voices.md) owns the current catalogue and acceptance. This page holds unfinished functional extensions. Definitions remain in [Azan features](../../../Azan/features.md), [Calendar features](../../../Calendar/features.md) and [Place sources](../../../Azan/Prayer_Times/place_Sources.md).

**Owner scope update, 2026-10-27:** the current adhan selection is enough; further source discovery is paused. Older-four listening quality, hardware scheduled delivery and iOS remain under Platform and verification rather than an open catalogue-expansion task.

| ID | Unfinished part | State and dependency |
| --- | --- | --- |
| Z7 | Suggest a time zone for typed coordinates from the nearest bundled city. | Later. Owner questioned its value on 2026-10-26; prioritize reciter listening and adhan voices. [Parked scope](../../../Azan/Prayer_Times/coordinate_Time_Zones.md). |
| Z7 | Name the nearby city after a device location reading. | Later; existing city data can support the lookup when selected. |
| Z7 | Province/state names for cities with the same name. | Waits for the owner's yes to fetch the region data. |
| Z7 / SD6 | Arabic city names. | Waits for the interface-language choice and an approved, licence-checked alternate-name subset. |
| Z3 | The reader's custom calculation angles. | Later; the 23 named methods are built. Custom values need explicit validation and provenance distinct from an authority's method. |
| Z9 | A qibla compass driven by phone sensors. | Later; needs sensor, heading and device verification. The numerical bearing is built. |
| C6 | A sourced explanation of what each special day means. | Waits for the owner's trusted source. Existing names, dates and source notes are built. [Special days](../../../Calendar/special_Days.md). |
| C10 | Recommended fasting days. | Waits for a scholarly source chosen by the owner. Never make the list from memory. |
| C11 | The Ramadan page: its days and sourced guidance about its nights. | Partly blocked. The dates and Imsak/iftar helpers exist; the religious guidance needs the approved source. |
| C12 | A month-by-month moon-sighting count entered by the reader. | Later; needs rules for recording announcements and conflicts with the common day adjustment. |
| C8 | The Hijri date in the reader header or on a shared card. | Later; only if the owner wants these extra locations. The date elsewhere is built. |

A larger city list is conditional on readers missing towns, not an automatic asset download. The phone permission checks, iOS prayer notices and the accuracy harness are under [Platform and verification](Platform_And_Quality/linker_Platform_And_Quality.md). The muezzin animation (Z15) and parked prayer-figure animation remain in their existing [design](../../../Azan/Adhan/muezzin_Animation.md) and [figure](../../../Prayer_Figure/cloth_And_Animation.md) records; no design work is assigned by this list.
