# Device check: the call to prayer

What to run on a device to see the alarms, notices and permissions the call to prayer depends on, and what stays the owner's check. The facts about the phone itself (the app-op for exact alarms, the notification question, what a restart and `am kill` do) are in the `app-skills` skill, page "Notices, alarms and permissions". What the app does is in [Notifications and alarms](../../../Azan/Adhan/notifications_And_Alarms.md), and the playback of the voice is in [Reviewed adhan openings](adhan_Openings.md).

```bash
uv run .agents/skills/app-skills/Code/Device/app_state.py all     # permissions and app-ops, the alarms the app set, the notices it posted (perms, alarms or notices alone)
```

- **Getting a real alarm soon:** the emulator clock is the machine's (Berlin). Turn on the prayer that is nearest and choose a 30 minute reminder, so the first alarm comes in about the time left to that prayer minus 30 minutes. `app_state.py alarms` shows when. Never `am force-stop` the app after the alarms are set: it takes them away.
- **The alarm that fires at a real prayer time** on a real phone (Doze, screen off, audio focus, a restart) is the one part nobody has proven yet. It is the owner's check in [On the phone](../../../../Live_Working/Owner_Checks/on_The_Phone.md). A dark, locked phone still answers `app_state.py`, `logcat` and `dumpsys`, so the result can be read afterwards without unlocking it; the skill's page "A plugged-in phone must not sleep" covers the rest.
- **The notice question (seen 2026-11-01):** Hear plays without notices (since 2026-11-02), so the phone's own question comes only when a call is chosen or switched on (`device.py texts` reads "Allow ... to send you notifications?" with Allow and Don't allow). Only the owner answers it: never tap Allow, and never Don't allow either, because two refusals make the phone stop asking for good. Before the first answer `adb shell dumpsys notification` lists the app with `importance=NONE userSet=false`. A voice that plays shows in `adb shell dumpsys audio` (a started player of the app's uid) or `adb logcat -s AdhanPlayback`.
- **Not proven by the adhan fixtures:** the fixtures and the observer of [Reviewed adhan openings](adhan_Openings.md) never deliver an alarm. Source listening, real transport, native decoding and an actual scheduled call are separate proofs.

## One-time check

Use [Test prayer notifications](../../../Azan/Adhan/notifications_And_Alarms.md#test-prayer-notifications). Compare `app_state.py alarms` before, during and after a test. The immediate test should leave the schedule unchanged. The delayed test adds one alarm until cancellation or delivery. Tap **Test now** or **Play now** during the countdown and verify that the alarm disappears immediately and nothing fires again at the original deadline. A silent test should post a test notice without starting the audio service. Confirm the test with the app in the background. Repeat with sound only when the owner is ready. In Tatmain, verify that **Adhan test** shows the full player without a prayer name, even before location setup. Tap where Stop will appear. Check that the first tap only reveals **Stop and close** and the next tap stops and returns. Check that Back returns too. At eight seconds the service and notification should end and **Replay** should appear. Replay once, then use **Done** and compare the regular alarms again.

The [ready](../../../../../Code/Development/Preview/Flows/Prayer_Check/ready.txt) and [blocked](../../../../../Code/Development/Preview/Flows/Prayer_Check/blocked.txt) walkthroughs use the fixed scheduler. They cover permission actions and cancellation. The [immediate sound walkthrough](../../../../../Code/Development/Preview/Flows/Prayer_Check/immediate.txt) checks that exact alarms can be off when testing sound now. The fixed scheduler cannot deliver an Android notification.

## Permission handoff on a phone

Test the [permission status](../../../Azan/Adhan/notifications_And_Alarms.md#permission-status) with calls selected. Capture the top of Call to prayer before the owner grants notifications. Return from Android after each permission and check that the next action replaces the previous one. When the card clears, verify the scheduled entries with `app_state.py alarms`. A checked switch alone shows a saved choice.

For an audible check, agree on the time with the owner. Check the scheduled identity, the app’s active audio player, its notification and Stop. Verify that Stop releases playback and leaves the other scheduled calls in place. “Test now” and “Play now” bypass scheduling. A short test alarm cannot prove that a sleeping phone will wake for a prayer, so record the two checks separately.

## Automatic player display

Run `uv run Code/Development/Device_Checks/Adhan/display.py --device SERIAL --seconds 60` just before the scheduled start. The observer prints changes in the playback service, screen power, keyguard and player focus. It never wakes the phone, captures the screen or saves the name of the app underneath.

- For **Open over other apps**, check both the in-app switch and the Android **Appear on top** grant. Leave a neutral app such as Calculator in front. Look for the player gaining focus when playback begins, then the previous app returning on completion. Repeat with each permission or switch missing to check the notification path.
- For **Show on lock screen**, check the full-screen grant separately. Only the owner locks and unlocks a personal phone. Look for the screen waking, the player gaining focus and the keyguard remaining present underneath it. No notification tap should be needed.
- The ordinary sound test and a replay intentionally do not request either automatic display. A muted scheduled fixture checks presentation only. Confirm audible playback and device idle behaviour separately.
