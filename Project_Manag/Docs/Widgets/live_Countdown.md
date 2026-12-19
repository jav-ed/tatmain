# Live prayer countdown

On supported Android phones, open Settings → Appearance → Widgets → Gallery → Live prayer countdown. Choose the prayers and how early to begin. The feature starts off. The initial choices are Progress, 15 minutes and the five prayers. Sunrise is excluded. Changing these choices leaves calls, recordings and reminders alone.

| Style | What to look for |
| --- | --- |
| Progress | A bar advances each minute. Android runs a countdown in seconds during the last minute, or for the whole window in Power saving mode. |
| Timer | Android counts down by the second and shows the start time. |
| Prayer time | The start time is the short status text. The expanded notice also names the following prayer when available. |

**Prayer times** opens the app’s timetable. **Unpin** dismisses just this prayer. Turning the countdown off cancels the notice and its alarm. Turning it on again includes the current prayer if it is still ahead and within the selected window.

## Android delivery

- `androidApp/.../call/countdown/CountdownPlan.kt` uses the existing seven-day [prayer schedule](../Azan/Adhan/notifications_And_Alarms.md) with the saved place, adjustments, Friday names and clock. The window can start 5, 10, 15 or 30 minutes early. No place or no usable times means no countdown.
- `CountdownDelivery` schedules the next start independently of the current notice. During an active window a second alarm asks for the next drawing or the end of the countdown. Both use non-waking RTC alarms. The receiver checks the current time before posting. The notice expires at prayer time. The next alarm follows the schedule after a restart, app update, clock change or return from Android settings.
- **Power saving (2026-12-19).** Samsung can defer ordinary exact alarms even while the screen is on. The start uses an idle-capable alarm only if it is at least ten minutes from every scheduled reminder and call. This protects the [idle alarm quota](https://developer.android.com/training/monitoring-device-state/doze-standby). A shorter gap, including a five-minute countdown before an enabled adhan, can delay the countdown. A delivered call or reminder also checks for an active window. The progress bar can pause if the process sleeps. Android owns the clock and timeout.
- `CountdownNotification` owns a quiet channel. It asks for promotion only with notification access, an eligible channel and live update access. Scheduling also requires Alarms & reminders. Android 16 or newer is required. The in-app preview uses Tatmain’s Dusk illustration. Android draws the actual notification and decides how much appears on other surfaces.

## Device checks

Open the countdown during its window. Use [the countdown check](../../../Code/Development/Device_Checks/Widgets/live_countdown.py) with `uv run Code/Development/Device_Checks/Widgets/live_countdown.py --device SERIAL live`. Use `scheduled` after Unpin with another prayer selected, and `off` after disabling the feature. The check reads Android’s notification and alarm records without operating the phone. Inspect the notification shade, status bar and lock screen separately.

**Platform differences (2026-12-19).** An early Android 16 test image requires colourization to pass its promotion check. Current [Android Live Update requirements](https://developer.android.com/develop/ui/views/notifications/live-update) disallow it. The app explains when the platform rejects the notification structure. On Samsung One UI 9, a promoted notification can still show only the drop in the status bar. Samsung puts the clock immediately after the title, so reserve a gap before a running timer and hide the duplicate timestamp on Progress. [Samsung’s Now Bar settings](https://www.samsung.com/uk/support/mobile-devices/how-to-use-the-now-bar-on-the-lock-screen-of-your-samsung-galaxy-device/) also affect lock screen visibility.
