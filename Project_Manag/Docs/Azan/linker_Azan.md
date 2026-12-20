# Azan: prayer times, the call to prayer and what goes with it

Tatmain calculates prayer times on the phone and keeps the reader’s place private. This folder covers calculation methods, the qibla, Ramadan, voice selection, listening and scheduled calls.

The [feature table](features.md) distinguishes working features from review builds and planned work.

- [Open tasks](open_Tasks.md) covers listening reviews, timing downloads, approvals and phone checks.
- [Screens](screens.md): the pages of the topic and how the reader gets to them.
- [Prayer time libraries](../Investigation/Libraries/Azan/linker_Azan_Libraries.md): which library we found, why we take Adhan's code over instead of depending on it, the accuracy test against Aladhan and official timetables, and the open tasks of the core.

**Prayer times** (`Prayer_Times/`): how the times are computed and where the place comes from.

- [Calculation methods](Prayer_Times/calculation_Methods.md): the methods we offer with the angles and where each number was read (two sources where they exist), the Asr choice, the high latitude rules, the adjustments, how the times are computed and how they are checked against an independent source.
- [Qibla](Prayer_Times/qibla.md) covers the Android compass, the offline diagram and when a direction is unreliable.
- [Place and privacy](Prayer_Times/location_And_Privacy.md): how the reader gives the place (a city from a list, coordinates, the device), the permission wording and what the Privacy page says.
- [Where the places come from](Prayer_Times/place_Sources.md): the answer to "GPS, a list or both, and is the world too big": 34,145 places inside the app (0.58 MB), why no per-country download and no service of ours, the numbers measured, the options compared and the open tasks. The naming rule for places is in [How places are named](../Decisions/place_Names.md).
- [Coordinate time zones](Prayer_Times/coordinate_Time_Zones.md): the offline nearest-city suggestion, explicit acceptance, geographic limits, code ownership and verification.

- [The adhan](Adhan/linker_Adhan.md) covers adding or retiring a voice, preview controls, timing review, scheduled playback and alarms.

Connected topics: the [prayer figure](../Prayer_Figure/linker_Prayer_Figure.md) (the faceless man who makes takbeer, the picture of the "Prayer times" line, and the parked animation of the prayer), the [Islamic calendar](../Calendar/linker_Calendar.md) (the Umm al-Qura rule of Isha in Ramadan needs the Hijri date, Ramadan helpers need it too), [Downloads](../Decisions/downloads.md) (an adhan voice is a download kind), [Thanks](../Thanks/linker_Thanks.md) and Permissions (Quran_Resources, `Project_Manag/Docs/External/Permissions/linker_Permissions.md`) (the provider of a voice is thanked and asked), the [natural voice](../Brand/natural_Voice.md) for every text.
