# Prayer times notification

In **Settings → Appearance → Widgets → Gallery → Prayer times notification**, turn on **Show prayer times**. One silent Android notification shows the day at the saved prayer place. Tap it to open Prayer times. Tap the chevron to see more. A home screen widget, an Adhan and a live countdown are all optional.

| Choice | What changes |
| --- | --- |
| All six (default) | The five prayers and sunrise share a row. Expand for a list. |
| Now & next | Two times with larger figures. Expand for the same list. |
| Horizon | The selected time over the Dusk landscape. Expand for a taller view and the day’s times. |
| Current prayer (default) or Next prayer | Mark the current prayer or the one ahead. Sunrise ends the Fajr highlight. Before Fajr and between sunrise and noon there is no current highlight. After Isha, the next Fajr belongs to tomorrow. |
| Always visible (default) or One at a time | Keep the timetable alongside the [live countdown](live_Countdown.md) and scheduled Adhan, or give them its place until they finish. |

On a narrow screen, with larger type or a 12-hour clock, expand for the full list if the compact view shows two times. On Android versions that allow swiping the notification away, **Show again** brings it back. Otherwise it returns at the next time in the row or at local midnight. Turning it off cancels its own refresh. Android controls grouping, dismissal and delivery when the phone sleeps.

## How it works

The Android code lives in `call/timetable`. The [prayer widget](prayer_Widget.md) supplies the six times, Friday naming, clock, calendar and next change. The preview and notification share one drawing. Horizon uses the verified Dusk panorama when installed and the bundled Dusk preview otherwise. No image download starts from the notification.

One non-waking redraw uses the same scheduling policy as widgets. The receiver rechecks the local day after boot, app updates and changes to the clock or time zone. A swipe carries the interval end so a late dismissal cannot hide another prayer. With no place, no usable times or blocked notification access, the settings page explains what needs attention.

## Device check

Run `uv run Code/Development/Device_Checks/Widgets/live_countdown.py --device SERIAL scheduled --timetable visible`. Choose `live`, `scheduled` or `off` for the countdown. For the timetable use `visible` for one quiet ongoing notification, `hidden` after a swipe or during a handover, and `off` for no notification or redraw. On Samsung, Android can group both visible entries under an extra summary. Count each feature by its own tag (2026-12-20).
