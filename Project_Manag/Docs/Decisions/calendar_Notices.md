# Notices before chosen calendar days

C9 adds optional quiet reminders before dates in the existing special-day catalogue. No day is selected by default. Source names, dates and community/dispute notes retain their existing meaning; the feature supplies no religious guidance. [Special days](../Calendar/special_Days.md) remains the source authority, including the owner's undecided default list.

## Timing and scope

The selected count and day adjustment determine every occurrence. A source with alternative dates keeps every candidate, and a multi-day entry keeps every date. Simultaneous entries share one notice without losing names or source notes. Stable IDs are paired with the existing values in `SpecialDays`; labels and order do not become persistence keys.

These are **explicitly approximate calendar reminders**, planned for local noon on the civil day before a date, in the device's time zone. They use actual zone offsets for each date, including daylight saving. Delivery after six hours, after a date/zone change, or after cancellation is skipped; opting in after noon does not create a catch-up notice. Notification text includes the full target date, the count and its uncertainty. The app's existing midnight-based calendar convention is unchanged.

Android uses `AlarmManager.setWindow` with `RTC`, a six-hour window and a separate low-importance, silent channel. This intentionally non-wakeup reminder does not use an exact alarm or an idle-exemption quota. Prayer alarms retain their exact-time contract. [Android alarm guidance](https://developer.android.com/develop/background-work/services/alarms) permits a window for work without a precise-minute requirement; [notification permission guidance](https://developer.android.com/develop/ui/compose/notifications/notification-permission) owns the permission rules. Both were checked on **2026-10-26**. Battery restrictions can defer delivery beyond the window, when the receiver skips it.

The rolling plan covers the coming 365 days, clipped to the count's supported dates. A year boundary may require occurrences in three Hijri years. Opening the app, persisted choice/count changes, boot, app update, wall-clock/time-zone changes and a delivered notice refresh the plan. The settings page says how far it currently plans; opening the app at least once a year renews it even with no intervening notification.

## Ownership and lifecycle

```
core/calendar/notices/          # choices, versioned store, pure date plan, platform contract
feature/calendar/notices/       # control and the existing switch/permission UI language
androidApp/.../calendar/notices/ # process worker, disposable metadata, alarms, channel, receivers
core/notifications/            # shared permission answer
androidApp/.../notifications/   # one Android question shared by prayer and calendar
```

The calendar/core folders keep their existing files; new behavior has its own purpose folder. `CalendarControl` carries the optional platform capability and a new route opens its page from the end of Calendar settings. The baseline was captured at **375 × 667** and rated **8/10**; it stays in place. The new page reuses the existing `SwitchRow`, explained text, buttons, spacing and palette. No redesign or new asset is warranted. Checkpoint before this task: `2b32ca5`.

`CalendarNoticeStore` has one versioned key. Absence explicitly migrates to no selected days; unknown saved IDs are a hard error. The Android process worker observes both stores and handles rebuild requests sequentially from persisted values. This makes a preference save the owner of a new native plan, including changes made without the notices page open. Android notice permission is shared; each service checks its own channel, so disabling prayer's channels does not disable calendar reminders. `NoticeAnswer` and the Android permission question were extracted for their second consumer, preserving the prayer interface and exact-alarm behavior.

Tapping a new calendar or prayer notice also reaches its destination while the app is open: a typed channel queues the request until Ready, closes the global player sheet and opens the page above the existing stack. Back returns to the retained reader entry and its draft. Cold starts keep the existing startup route.

Only scheduled metadata is in `calendar_notices.xml`, excluded from cloud backup and device transfer. Choices remain in the normal settings store. A rebuild in a new process preserves a still-valid alarm already in flight, but only when it matches the unchanged saved plan. Within that delivery window it cannot generate a late opt-in or revive a notice already removed after delivery. Rebuild and delivery serialize file changes, and the file is saved before new alarms are armed. Delivery rereads the saved count/selection before posting, so a preference change does not have to wait behind a queued rebuild to cancel an arriving notice. Receiver work uses `goAsync` and awaits renewal before finishing. Errors in data/persistence are not replaced with another count or a default list.
