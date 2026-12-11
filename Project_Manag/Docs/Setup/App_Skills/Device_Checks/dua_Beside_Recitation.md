# Device check: a dua beside the recitation

Used on 2026-11-08 to prove the second player of the duas (block Z-D12, [listening to a dua](../../../Dua/Redesign/listening_To_A_Dua.md)): the recitation pauses when a passage starts and comes back by itself, a call and a turn of the phone do not make two voices sound, and sending the app to the home ends the passage. Read it before changing `SecondPlayer`, the second engine or the focus handling of either player. It reads and drives with the tools of the `app-skills` skill (page "Drive an Android device").

**Silent on purpose.** The emulator starts with `-no-audio`, so the check makes no sound in the room; the players, the focus and the states are the real ones of Android 14. Use it at night. A phone plays for real, which is the owner's check ([the phone list](../../../../Live_Working/Owner_Checks/on_The_Phone.md)).

## Set up

A debug build holds the duas file (the real list is in debug and release-check builds only), so install an existing debug APK without building: with the emulator up, `uv run .agents/skills/app-skills/Code/Device/build_and_run.py --no-build --device emulator-5554`, then the audio of the two surahs: `uv run Code/Development/Device_Checks/install_audio.py ar.alafasy-64kbps --surahs 1,2 --device emulator-5554` (293 files). Start the emulator with `emulator.py start`: it refuses when the machine has less than about 7.5 GB available (see [Drive an Android device](../../../../../.agents/skills/app-skills/Operations/drive_Android_Device.md#be-gentle-with-the-owners-machine)).

Walk the app with `device.py` (Menu → All surahs → "Listen to Al-Baqara", then back, Menu → Duas → "Prophetic Duas" → search "Ismail" → the dua of Ibrahim and Ismail at the Ka'bah, scroll to the passage, "Listen"). Read the audio after each step with:

```bash
uv run .agents/skills/app-skills/Code/Device/audio_focus.py --device emulator-5554 --events 12   # focus stack, the app's players, what they did and when (reads only, needs no screen)
```

## What the readings must show

| Step | Focus stack (last line on top) | Players of the app |
| --- | --- | --- |
| A recitation plays | the app, `GAIN` | one `started` |
| Listen on a passage | the app, `GAIN`, one line: the recitation player was paused first, then the passage player asked for focus, so the recitation player lost it and gave it up (an `abandonAudioFocus` of the app about 4 ms after the `requestAudioFocus`) | the recitation `paused`, a new one `started` |
| The passage ends | the app, one line again | the recitation `started`, the passage player released |
| A call rings (`adb emu gsm call 5551212`) | the app with `loss LOSS_TRANSIENT`, `com.android.server.telecom` `GAIN_TRANSIENT` on top | both `paused`: the recitation stays paused, it does not slip in |
| The call ends (`adb emu gsm cancel 5551212`) | the app, one line | the passage player `started` again by itself, the recitation still `paused` until the passage ends |
| A turn of the phone (`settings put system accelerometer_rotation 0` then `user_rotation 1`, back with `0` and `1`; emulator only) | unchanged | unchanged: the passage keeps sounding and the card still says Pause; the recitation resumes when it ends |
| `adb shell input keyevent KEYCODE_HOME` while a passage sounds | the app, one line | the passage player released, the recitation `started` at once |
| The reader paused the recitation by hand, then Listen | the app, one line | the recitation stays `paused` (no new event for it), the passage player `started`. The card's Pause pauses the passage ("Paused at ayah 127"); leaving the page ends it (the passage player `stopped` and released) and the recitation is still `paused` |
| The reader presses Play on the bar while a passage sounds | the app, one line | within about 30 ms the recitation `started` and the passage player `paused`, `stopped` and released; the card says Listen again: the reader's hand on the recitation wins |

At no moment may two players of the app be `started` together.

## On the owner's phone

`audio_focus.py` reads the Samsung phone too. Its dump has a `MultiFocusStack` (one stack per output, 2 is the speaker) and its focus log also says what the app was told: `handleLoss` with code -2 is a short loss (a call, a camera sound), `handleLoss` without a code is for good, `handleGain` is the way back. On a Samsung a paused ExoPlayer keeps its place in the stack (no abandon on pause), so the line stays after a pause by hand.

The walk needs a reciter whose recording starts at an ayah ([start from an ayah](../../../Decisions/start_From_An_Ayah.md)). On 2026-11-09 the phone's reciter was Ahmad Al Nufais (one file per surah), so every card said "This recording cannot start at an ayah", offered "Choose another reciter" and had no Listen, which is the designed refusal and not a fault. The real hand-over needs Mishary Alafasy, whose audio of surahs 1, 2, 5, 18, 36, 67 and 112 is on the phone. An agent does not change the reciter of the owner's phone.

Sharing needs no sound. "Share as text" and "Share the image" (after the look: Green, Paper, Night, Sand, with or without the translation) both open the system share sheet (`com.android.intentresolver`). Check only which activity is in front (`adb shell dumpsys activity activities | rg topResumedActivity`) and press Back: the sheet lists the owner's contacts and its text holds the passage, so do not read or capture it, and never choose a recipient.

The `Back` and `Home` of `device.py tap` can hit the phone's own navigation bar (the words match its buttons): `Home` left the app for the phone's home screen once. Tap the app's arrow by point (`tap --at 85,168`) when the app's own back is meant.

## Gotchas

- **Both hand-overs are the same move.** Whoever asks next takes focus and the holder before it is told it lost it and abandons within milliseconds: the passage takes it from the recitation, and at the end the recitation's `play()` takes it back from the passage player. Expect a `requestAudioFocus` and an `abandonAudioFocus` of the app a few milliseconds apart at each, and a stack of one line afterwards. The recitation comes back because the coordinator plays it again, not because a focus gain woke it: a player that lost focus for good never resumes on its own, which is why the coordinator pauses it first.
- **The emulator keeps the rotation it was left in.** Read `settings get system accelerometer_rotation` and `user_rotation` first (1 and 0 here) and put them back.
- **Write `adb -s emulator-5554` as a shell function, not a variable** ([why, in the gotchas of the device recipe](../../../../../.agents/skills/app-skills/Operations/drive_Android_Device.md#gotchas-we-hit)): the first turn of the phone in this check was skipped without a sign that way.
- **A device listing prints the screen's Quran text.** `device.py texts` returns what the app shows, so keep its output out of notes and documents.
