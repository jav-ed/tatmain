# Next prayer and Prayer times

Both Android widgets open the prayer page. A reader without a place can choose it there. Both use the same [drawing and refresh code](building_Widgets.md).

## Where the code lives

`shared/.../feature/prayer/widget/PrayerWidgetState.kt` maps the reader’s prayer outlook into Ask (choose a place), Quiet (times unavailable) or Ready (the next prayer, times, place and date). It uses the app’s names, clock and calendar. The two providers in `androidApp/.../widget/prayer/` share the faces in `design/drawing/prayer/`.

## The faces

**Prayer times always shows the times of the day** (owner, 2026-12-22). Only Next prayer, and a reader who chooses Next only, sees one prayer alone. `design/drawing/prayer/PrayerLayout.kt` is the one place that decides, from the size, the text size, the length of the clock and the reader's choice. Every design draws the same layouts:

| Layout | Where | What it shows |
| --- | --- | --- |
| Thread | One row high (80 dp and more), four columns | The six times along a line, the time left under the next one |
| Row | Lower strips | The six names and times, as large as they fit |
| Table | Two columns wide, and any low card with very large text | The six times as a list over the whole card |
| Beside, Grid, Below | Two rows and higher | The next prayer large, with the times as a list or in rows |
| Line, Focus | Next prayer | One prayer, with the time left and the date |

On wide Paper cards, Meridian and Plain favour the list beside the clock. Olive and Bookplate usually put the six times below it.

**The thread** (owner, 2026-12-22). The gold line runs through the times that have come and moves on steadily between two of them. `DayProgress` in the shared code says where it stands and `DayThread.kt` draws it: along one row, above the times of a card and beside the list. Once Isha has come, the way to Fajr begins at the edge.

**Gold is what has come in, green is what comes next** (owner, 2026-12-22, in every size and design). Circles stand at the six times: filled in gold once a time has come in, open before that. Only the gold line shows how far the day has come, and it ends short of the next circle until that time is there. The name, the time, the circle and the time left of the next prayer are green (`Inks.coming`, light on a dark ground, deep on a light one). Two earlier versions were dropped because they read as if Fajr had already come in: a filled gold dot on the next prayer, and a dot at the end of the line. A bar for each stretch was busier, and a night that begins with Isha would have hidden tonight's Isha. Sunrise is a time on the thread and no prayer, so it never turns green. The sun on the dial of Meridian travels from the last prayer to the next.

**After Isha** Fajr stands with tomorrow's time and is marked as next (`comingTimes`), so the table agrees with the large line. The [notification](prayer_Notification.md) keeps the day as it was.

**No line for the place or the date** (owner, 2026-12-22). “My place”, the name of a place the phone found by itself, is never shown. The date stands beside the time left. The Place switch is off for new widgets and appears only for a place with a name. Switched on, the place gets a line above, with the date at its other end. Copies placed before keep what they had.

## When it is drawn again

The widget is not redrawn every minute: the time left is an Android `Chronometer` that counts down by itself. It is drawn again:

- **At the next moment that changes it**: the next prayer time (sunrise included) or midnight at the reader's place, whichever comes first. One `AlarmManager` alarm (RTC, never wakes the phone) is set for it; exact when the app may set exact alarms, else within about ten minutes, and [also in Battery saver](building_Widgets.md#how-a-widget-is-drawn-again).
- **In small steps while the thread or the dial is shown**: after a sixteenth of the way between two times, at the earliest after ten minutes. It has an alarm of its own (`WidgetRedraw.scheduleStep`), so a late step never delays a new prayer. It does not wake the phone. On Android 11 and older, and without exact alarms, the steps wait while Battery saver is on.
- **When the reader leaves the app** (`MainActivity.onStop`), so a new place, method or theme shows at once.
- **After a restart, an app update, a clock change or a time zone change.**

How the alarm, the receivers and the "nothing runs without a widget" rule work for every widget is in [Building a widget](building_Widgets.md).

**Time left (2026-12-19).** Android’s launcher clock continues below zero while an inexact redraw is pending. When exact alarms are unavailable, the widget shows the prayer name and full clock time with the space for the timer removed. The editor explains how to enable Alarms & reminders. The reader’s Time left preference survives this change. Granting access triggers a redraw.

On narrow strips, a 12-hour time or a heading such as “Fajr tomorrow” uses a second line. A long place name can end with an ellipsis. Its full name remains in the spoken description.
