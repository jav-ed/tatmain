# Azan: notifications and alarms

A call to prayer must come at the minute, even when the phone sleeps. What the platforms allow, read on 2026-10-11 from the [Android documentation on alarms](https://developer.android.com/develop/background-work/services/alarms) (nothing here is from memory):

## Permission status

**2026-12-16.** The Home prayer overview and Prayer times show one **Review** action below the next prayer. It opens **Call to prayer** without requesting access. Settings shows the same reason in its Call to prayer row. All three use `CallSettings.deliveryIssue` for the whole schedule, so a later prayer can need attention even when the next one is off. Keep the saved sound visible and editable separately.

A switch keeps a person’s choice even when Android cannot deliver it. `CallSettings.nextSetup` in `feature/prayer/call/setup/CallSetup.kt` selects the next action above the switches. With no prayers selected the page makes no automatic permission request. With a selection, resolve the place first, then notifications, then exact alarms. Only show the playback category when a voice is selected and the other permissions are available. An unavailable playback channel still allows quiet notices and reminders.

Use one card because Android can report all channels as unavailable when notifications are off. A stack of warnings made one problem look like three, while a separate setup page would hide the saved choices. The first call can request notifications. After a denial the reader can try again or go to settings when Android no longer offers the question. A disabled category opens its own settings. The scheduler checks access again when the activity resumes. Keep access checks in the scheduler even when the page explains them.

## Test prayer notifications

Open **Call to prayer → Test prayer notifications** even before choosing a place or enabling a prayer. The sheet uses the same permission checks as setup. When both tests are available, [ActionPair](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/components/controls/ActionPair.kt) gives them equal width and stacks them if either label needs more room.

- **Test now** sends a silent notification immediately. With **Include adhan sound** on, the button reads **Play now**. Either action works without exact alarms.
- **Test in 15 seconds** also checks Android’s exact alarm delivery. Leave the app to test background delivery. Closing the sheet keeps the test running. **Cancel** clears the test. Choosing the immediate action during the countdown cancels the alarm and delivers the same test once.

Each attempt starts silent. A sound test plays the installed default recording at the chosen prayer volume for up to eight seconds. In Tatmain, the [full-screen player](listening_Player.md) opens as **Adhan test** without naming a prayer. Tap the scene to reveal **Stop and close**. Stop and Back return to the previous screen. A completed sample offers **Replay** and **Done**. Outside Tatmain the playback notification offers Stop. An active adhan prevents a sound test. A real prayer takes priority over a test. Only the listener can confirm that a sound was audible.

The [shared test contract](../../../../shared/src/commonMain/kotlin/com/example/quran/core/prayer/call/PrayerTest.kt) defines the time window. [AndroidPrayerTest](../../../../androidApp/src/main/kotlin/com/example/quran/call/AndroidPrayerTest.kt) uses the regular alarm and receiver with a unique, single-use ticket stored separately from the weekly schedule. Cancellation invalidates that ticket before cancelling the alarm. Late or duplicate broadcasts cannot start audio. A reboot never rearms a test. The timer never reports delivery by itself.

See [device checks](../../Setup/App_Skills/Device_Checks/call_To_Prayer_Alarm.md) for what a short test can establish.

## Android

- **Exact alarms need a permission.** From Android 12 an app that sets an exact alarm must declare `SCHEDULE_EXACT_ALARM` or `USE_EXACT_ALARM`, otherwise a `SecurityException` occurs. `USE_EXACT_ALARM` is granted automatically and cannot be revoked, but it is for a limited set of apps whose core function is precise timing (the page names an alarm clock or a calendar app as examples, and says a Google Play policy applies). `SCHEDULE_EXACT_ALARM` is granted by the user: **not pre-granted on a fresh install that targets Android 13 or newer**, denied after a restore onto a new Android 14 phone, and revocable. When it is revoked, the app stops and all its exact alarms are cancelled.
- **So the app asks, in words, and checks.** Before it sets an alarm it calls `canScheduleExactAlarms()`. If the answer is no, the screen says plainly that the call cannot come at the exact minute, why, and offers to open the setting (`ACTION_REQUEST_SCHEDULE_EXACT_ALARM`), after explaining what the alarm is for. **It does not quietly set an inexact alarm instead** (the project rule: a hard, described stop, never a soft fallback).
- **Which permission for the store:** the first plan is `SCHEDULE_EXACT_ALARM` with that explanation. Whether Google Play lets a prayer times app use `USE_EXACT_ALARM` has to be read in the Play policy before a release (not read yet, [open issues](../../../Live_Working/open_Issues.md)).
- **Which call:** `setExactAndAllowWhileIdle()` for an alarm that must fire even in battery saving, since alarms do not fire in Doze otherwise. `setAlarmClock()` is the most reliable and shows a clock icon, but "can significantly affect the device's resources", so it is not the first choice.
- **After a restart** all alarms are cancelled. The app declares `RECEIVE_BOOT_COMPLETED` (works only after the app was started once), and a receiver sets the next alarms again; the receiver is enabled once the reader has turned the call on.
- **The notification** itself needs `POST_NOTIFICATIONS` on Android 13 and newer: asked when the reader first turns a call on, with the reason said first. A channel for each kind (adhan with sound, a quiet notice, a reminder before the prayer) so the phone's own settings can tune each.
- **The sound:** the adhan plays from the downloaded file through the media player of the app, with the audio focus set so a recitation that is playing is paused, then offered again. The volume follows the alarm or media stream the reader chooses.

## Lock screen player

**Call to prayer → Adhan screen → Display** offers **Show on lock screen**, initially off. Android 14 and later may require [full-screen access](https://source.android.com/docs/core/permissions/fsi-limits). The explicit settings link appears when access is missing. Returning from settings refreshes the check. This access is separate from permission to play a scheduled call. Check [distribution eligibility](https://support.google.com/googleplay/android-developer/answer/13392821?hl=en) before publishing.

**Open over other apps** is independent and initially off. On an unlocked phone the normal full-screen notification path shows a banner. To request an immediate player instead, the reader must enable this option and allow **Appear on top** in Android settings. The service rechecks [Android’s background activity permission](https://developer.android.com/guide/components/activities/secure-bal) after the recording starts. Only an interactive phone without a visible keyguard can take this path. Tatmain opens its own activity, never creates a floating window, and does not identify the app underneath. Home and other apps follow the same rule. A denied grant leaves the notification and audio available. Recheck both grants on return from Android settings.

The playback service owns the only audio. A silent preparation notice satisfies the foreground deadline. At confirmed playback a scheduled call moves to a fresh foreground notification ID, retiring preparation. Android decides how to present the alert, subject to channel, device and quiet-mode settings. While another app is open the notification offers **Open player** and **Stop**. In Tatmain the existing player handles the call. A full-screen intent is requested only outside the resumed app, with opt-in and system access.

**Open player** opens an unexported activity in a separate task, excluded from Recents. It cannot dismiss the keyguard. The down arrow and Back leave the service playing. Stop ends the call. The activity closes on replacement, playback failure, focus loss or completion. Open and Stop carry the session token so an old action cannot control a later call.

## iOS

Written when a Mac exists ([Open issues](../../../Live_Working/open_Issues.md)): local notifications with a sound file, a limit on how many can be waiting at once (to be read in Apple's documentation then, so the app sets the next days only and sets more whenever it is opened), and no exact-alarm permission as such. Nothing here is verified yet.

## What is built on Android (Z12, 2026-10-21)

The quiet notice, with the system's own alarms and notices and no library. The code is `androidApp/.../call/`: `AndroidCallScheduler` (the phone's side of the shared `CallScheduler`: what the phone allows, the question, the settings pages, set and show), `CallAlarms` (one exact alarm for each call), `CallNotifications` (two channels and the notice), `CallStore` (the calls still to come, in a small file), and the two receivers in `CallReceivers.kt`. The page, the plan and the words are shared (`feature/prayer/call`, `core/prayer/call`).

- **Permissions in the manifest:** `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM` and `RECEIVE_BOOT_COMPLETED`, each said on the privacy page and held by `PrivacyClaimTest`. `USE_EXACT_ALARM` is not used (the test fails if it appears): Android 14 reserves it for calendar and alarm clock apps, and the Play policy for a prayer times app is not read yet.
- **The alarm:** `setExactAndAllowWhileIdle` on `RTC_WAKEUP`. Seen on the emulator (Android 14) with `dumpsys alarm`: `window=0`, `exactAllowReason=permission`, flags `0x5` (wake from idle, allow while idle). Each call has its own address (`quran-call:<id>`), so a call that stays is replaced and never doubled, and one that goes is cancelled.
- **Never late:** a moment that has passed is not set (`CallAlarms.arm`), and after a restart the calls that passed while the phone was off are dropped from the store.
- **Exact alarms on a fresh install.** The emulator starts with “Alarms & reminders” off. When the reader returns from Android settings, `onResume` checks access and schedules eligible calls again. The preview flows `Prayer_Page/delivery.txt`, `Prayer_Page/door_Needs.txt` and `Adhan_Voices/channel.txt` cover the three ways into setup with simulated permissions.
- **The channels:** "Call to prayer" (importance high, so it shows on the screen, no sound, no vibration: the page says "a quiet notice") and "Reminder before the prayer" (importance low, waits in the shade). The app cannot change a channel's importance after the phone knows it, only the reader can, so a change of these two needs a new channel id. A channel the reader switched off in the phone's settings counts as notices not allowed, and the page says so.
- **The tap on a notice** opens the prayer times with the main menu under them (the start route `prayer`). For notices created since the C9 change (2026-10-26), a typed request also opens the prayer page while the app is already running, above its retained back stack; Back returns to the prior entry. Native intent delivery still needs its phone check ([calendar notice implementation](../../Decisions/calendar_Notices.md)).
- **After a restart, an update, or the exact alarms allowed again:** `CallRestoreReceiver` sets the calls in the store again, when the phone allows exact alarms. Without that permission it sets nothing and says nothing: the page says so when the app is opened, and no inexact alarm is set in its place.
- **Backup:** the list of calls (`call_notices.xml`) is left out of the cloud backup and the transfer to another phone.

### On the emulator

The device steps for notices, alarms and permissions are in [The call to prayer on a device](../../Setup/App_Skills/Device_Checks/call_To_Prayer_Alarm.md). The release build (R8) has not been run with them.

**Not understood: the reader's allowance for exact alarms did not survive `adb reboot` on this emulator (twice).** After the restart the boot receiver ran (it started the process), found `SCHEDULE_EXACT_ALARM` at its default (denied) and, as designed, set nothing. Whether a real phone keeps the allowance across a restart is not checked here: it is a step of the owner's check on the phone ([on the phone](../../../Live_Working/Owner_Checks/on_The_Phone.md)). If a phone also loses it, the page says so when the app is opened and the call needs the reader to allow it again.

### Gaps and known limits

- **Doze allows one exact alarm per nine minutes for each app** ("neither `setAndAllowWhileIdle()` nor `setExactAndAllowWhileIdle()` can fire alarms more than once per nine minutes, per app", [Alarms](https://developer.android.com/develop/background-work/services/alarms), read 2026-10-21). A reminder 5 minutes before a prayer could therefore make the call at the prayer come up to 4 minutes late while the phone is in deep sleep or in battery saving. **Decided by the owner on 2026-10-21: the 5 minute choice is gone, the least is 10** (`CallSettings.REMINDER_CHOICES`, held by `CallPlanTest`). Not seen on a device. `setAlarmClock` for the call at the prayer (no such limit, but a clock icon in the status bar and a higher cost to the battery) stays the fallback idea if a phone shows lateness even at 10. The Samsung (Android 17) reports `allow_while_idle_quota=72` in an hour for exact alarms in `dumpsys alarm` (2026-12-22), so the nine minutes concern Android 11 and older.
- **Seven days without opening the app:** the calls run out, and nothing sets more until the app is opened or the phone restarts. **Decided by the owner on 2026-10-21: accept it for now and say it on the page** (`CallPageWords.SET_NOTE`: "open it at least once a week and the calls keep coming"). The automatic top-up needs the place, the method and the choices outside the app's window (a receiver that plans again); it is a later piece and not started.
- **Live notification routing** now has the shared implementation and a retained-back-stack walkthrough (C9, 2026-10-26); the actual Android PendingIntent/permission paths still need device verification.
- **The channels are in English** like the rest of the app; the phone's settings show them as written.
- **iOS:** `IosCallScheduler` is not started (needs a Mac). Apple's limit of waiting notices is to be read in its documentation then; the plan is 7 days with up to 10 calls a day (five prayers and a reminder before each), so at most 70 are waiting, and that may not fit.

## What the app sets, and when

### Downloaded adhan playback, implemented 2026-10-26

Z12/Z13 extend the quiet-notice implementation above without changing its existing channel IDs. The versioned saved request includes the explicit voice, prayer and volume. A reminder never carries a voice. `CallReceiver` consumes that request once and starts `AdhanPlaybackService` for audio; boot/update restoration only rearms future events.

The service immediately supplies an ongoing **Adhan playback** notification with Stop on a third silent channel. It checks that channel and app notices are allowed, reloads the saved prayer choice, and verifies the installed original off the main thread. The shared download store and its receipt are the single disk owner. Verified bytes are bounded to 8 MB and handed unchanged to the platform decoder; no URL, download or substitute enters playback. A missing/corrupt chosen recording fails explicitly. While the app is open, missing readiness also cancels future voice requests until that same recording is installed again.

Scheduled playback uses the reader's alarm/media choice; previews always use media. Transient audio focus lets normal recitation focus handling pause competing sound. Telephone/communication mode takes priority; focus loss ends the adhan without automatic replay. A normal `WAKE_LOCK` permission supports the player's CPU lock only while playing. Completion, Stop, failure and service destruction release the player, focus, source and work. The service is `START_NOT_STICKY`; it cannot restart a killed recording. Generation checks prevent an older decoder/notification callback from controlling a newer request. The page asks for the notices before the service has to refuse: [what Hear does](adhan_Playback.md) when they are off.

A requested exact alarm is a documented [foreground-start exemption](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start), checked 2026-10-26. The service rejects delivery more than 60 seconds late (or over two seconds early), checking again before audio starts; it never catches up missed calls. System Do Not Disturb and stream-volume rules remain in force. The seven-day renewal and reminder spacing limits above remain.

This is implementation, not native sound/Doze/reboot proof. [Playback evidence](adhan_Playback.md) separates the silent headless adapter and real local HTTPS downloads from the remaining [phone check](../../../Live_Working/Owner_Checks/on_The_Phone.md). iOS scheduling and audio still need Mac/platform work. Neither current original is verified for Fajr; no recording is cut or synthesized to create one.

The next seven days of calls for the prayers that are turned on, again whenever the place, the method, an adjustment or a choice changes, whenever the app is opened and after a restart (built on Android, see above). A call that has passed is never played late: if the phone was off, the app says nothing in the past tense and shows the next one.
