# Next prayer and Prayer times

Both Android widgets open the prayer page. A reader without a place can choose it there. Both use the same [drawing and refresh code](building_Widgets.md).

## Where the code lives

`shared/.../feature/prayer/widget/PrayerWidgetState.kt` maps the reader’s prayer outlook into Ask (choose a place), Quiet (times unavailable) or Ready (the next prayer, times, place and date). It uses the app’s names, clock and calendar. The two providers in `androidApp/.../widget/prayer/` share `design/drawing/PrayerFaces.kt` and `Timetable.kt`.

## The faces

| Picker entry | Preview | Main information |
| --- | --- | --- |
| Next prayer | 2×1 | Name and complete time |
| Next prayer | 4×1 | Name, time and optional countdown |
| Next prayer | 2×2 | Centred name, time and countdown |
| Prayer times | 4×2 | Next prayer with a row or a list of the six times |
| Prayer times | 4×3 | Room for two rows or a list |
| Prayer times | 4×4 | Room for a full list with Arabic names |

On wide Paper cards, Meridian favours the list beside the dial. Olive and Bookplate usually put the six times below the clock. Auto considers the design, available space, clock length and text size. Rows, List and Next only let the reader choose a layout. At narrow widths, short heights or very large text the next prayer takes priority over the timetable. The reader can change lettering, background and details for each placed copy.

## When it is drawn again

The widget is not redrawn every minute: the time left is an Android `Chronometer` that counts down by itself. It is drawn again:

- **At the next moment that changes it**: the next prayer time (sunrise included) or midnight at the reader's place, whichever comes first. One `AlarmManager` alarm (RTC, never wakes the phone) is set for it; exact when the app may set exact alarms, else within about ten minutes, and [also in Battery saver](building_Widgets.md#how-a-widget-is-drawn-again).
- **When the reader leaves the app** (`MainActivity.onStop`), so a new place, method or theme shows at once.
- **After a restart, an app update, a clock change or a time zone change.**

How the alarm, the receivers and the "nothing runs without a widget" rule work for every widget is in [Building a widget](building_Widgets.md).

**Time left (2026-12-19).** Android’s launcher clock continues below zero while an inexact redraw is pending. When exact alarms are unavailable, the widget shows the prayer name and full clock time with the space for the timer removed. The editor explains how to enable Alarms & reminders. The reader’s Time left preference survives this change. Granting access triggers a redraw.

On narrow strips, a 12-hour time or a heading such as “Fajr tomorrow” uses a second line. A long place name can end with an ellipsis. Its full name remains in the spoken description.
