# Tatmain on the home screen

Open Settings → Appearance → Widgets on Android to browse, add or edit Next prayer, Prayer times, Recitation, Continue reading and Date. The shared code supplies their words. Android uses Jetpack Glance. WidgetKit for iOS is still planned.

- [Building a widget](building_Widgets.md) covers the gallery, per-copy settings, shared renderer, refresh and preview commands.
- [The prayer times widget](prayer_Widget.md): the next prayer with the time left, the date and the six times; its three states, its faces at each size and text size, and its redraw at each prayer.
- [Prayer times notification](prayer_Notification.md) covers the daily timetable, its three designs and how it works alongside the countdown.
- [Live prayer countdown](live_Countdown.md) covers the optional Android notification, styles, timing and visibility.
- [Recitation](player_Widget.md) covers Halo, Madinah, Folio, playback controls and the first play after an update.
- [Continue reading](reading_Widget.md): the surah, ayah and page where the reader stopped, the tap into the reader there, and its faces.
- [The date](date_Widget.md): today in both calendars, the reader's first, and the next day that matters; its faces and its redraw at midnight.
- **Which widgets, and when (owner, 2026-12-19).** Now: the prayer times, Continue reading (the surah, ayah and page where the reader stopped; a tap opens it there), the Hijri date with the Gregorian beside it, and a small player. Later, each waiting on a decision: [Ayah of the day](ayah_Of_The_Day.md): how the ayah is chosen without harm, shown whole and exactly as imported, four ways to choose it and the open questions; [A dua of ours](dua_Of_Ours.md): which of our checked duas shows when, three ways and the leaning. WidgetKit support is planned for iOS.
- [Open tasks](open_Tasks.md): the picker preview, the checks still owed on a phone, iOS and the widgets after this one.
- [Libraries for widgets](../Investigation/Libraries/Widgets/linker_Widget_Libraries.md): why Glance on Android and WidgetKit on iOS, the other libraries compared and what Glance adds to the APK.

Connected topics: [Prayer times and the adhan](../Azan/linker_Azan.md) (the times, the place and the names the widget shows), the [Islamic calendar](../Calendar/linker_Calendar.md) (the Hijri date that leads its date line), the player's media panel and headphone buttons ([Background and devices](../Descr/Features/Audio_Player/background_And_Devices.md)), which are not widgets but the same glance from outside the app, [Device checks](../Setup/App_Skills/Device_Checks/linker_Device_Checks.md) (the board on a device).
