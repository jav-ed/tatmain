# Device check: a recitation outlives the app

Used on 2026-10-08 to prove the media service (A10). Read it before changing the playback service, the media session or `QuranApplication`. The commands are plain `adb`; to drive the screen use the `app-skills` skill (page "Drive an Android device").

Install the audio first (`uv run Code/Development/Device_Checks/install_audio.py ar.alafasy-64kbps --surahs 1,2`), start a recitation from the reader, then press HOME and the app switch key and swipe the app card up (`adb shell input swipe 540 1300 540 200 200` on a 1080x2400 screen). Then:

```bash
adb shell dumpsys activity services com.javedab.tatmain | grep isForeground   # isForeground=true, types=00000002 (mediaPlayback), category=transport
uv run .agents/skills/app-skills/Code/Device/audio_session.py Scratch/Audit/audio.json --seconds 20
uv run .agents/skills/app-skills/Code/Device/audio_session.py Scratch/Audit/audio.json --summarize # app-only states and positions, read offline
adb shell input keyevent KEYCODE_MEDIA_PAUSE     # also KEYCODE_MEDIA_PLAY and KEYCODE_MEDIA_NEXT
adb shell cmd statusbar expand-notifications    # then screenshot: the media card with title, reciter and buttons
```

Tapping the card opens the app on the surah being recited. The close button in the player bar must end with no `PlaybackService` in the first command. A swipe from the app switcher kills the activity but not the process, so the controller and the service share the same player (both live in `QuranApplication`).

## Bounded playback diagnostics (2026-10-25)

`uv run .agents/skills/app-skills/Code/Device/audio_session.py Scratch/Audit/audio.json --device emulator-5554 --seconds 20` records native media-session snapshots and adjacent `TatmainAudio` logcat. It observes playback; it does not start it or turn the snapshots into a test pass. Enable the diagnostic tag explicitly with `adb shell setprop log.tag.TatmainAudio DEBUG`, then disable it with `... INFO` afterwards. Logs contain queue indices, repeat passes, source bounds and positions, never Quran text. Read the ended event before the controller starts the next span part: the native duration must equal the supplied end minus start. Media3's reported clock can exceed that duration slightly at the ended callback (3,482 ms for a 3,460 ms clip was observed); do not treat that clock as a sample-level recording or conceal it by clamping diagnostics.

**App-only summary, 2026-10-26:** add `--summarize` to read an existing recording without adb or a running emulator; `--package` selects an exact package (default `com.example.quran`). The summary retains each matching session's active flag, playback state, position, metadata and raw state. It reports absent snapshots explicitly and never asserts success. Raw recordings remain unchanged. Parsing uses Android 14's indented session records and rejects incomplete or unsupported state shapes with their diagnostic; an invented `Session #` delimiter did not separate this device's output. Other packages in the same native dump, including Bluetooth sessions in ERROR, are excluded rather than attributed to our player.

The retained reciter recording exercised this reader offline: 40 snapshots, 13 without an app session, and the observed app states BUFFERING/PLAYING. The exact-package check excluded `com.example.quran.extra`, malformed native text failed, and the recording's hash stayed unchanged. A global count of `state:started` audio entries is also insufficient to identify our app's output. This is parser/controller evidence only; the emulator had audio output disabled. The [reciter catalogue verification](../../../../../Project_Manag/Docs/Assets/Reciters/catalogue_Verification.md) owns that preview's source identities, native download/resume evidence and listening limits. No new emulator run or regression-test execution was needed for these helper changes.

The original Pixel_8a emulator was at 96% of its 6 GB data partition during A8. Android's allocator refused a 27 MB APK despite 236 MB shown free, and `pm trim-caches 1G` freed nothing. The Android CLI's AVD creation command has no image/name selector; SDK `avdmanager create avd --name Tatmain_A8 --package 'system-images;android-34;google_apis_playstore;x86_64' --device pixel_8a` reuses the installed Android 14 image for an isolated check. Its new `config.ini` uses `disk.dataPartition.size=8G`; start it with `emulator.py start Tatmain_A8`. Never erase an existing AVD to make room for a check.

The new AVD installed the APK and had 6.5 GB free. During the owner's memory question, javPc had about 10 GiB available RAM and this emulator used about 3.5 GiB RSS; the earlier install failure was storage, not an observed RAM exhaustion. Its first boot displayed the known System UI ANR: dismiss it with Wait before opening routes. After choosing a reciter, wait for “This is your reciter” before a capture helper force-stops/reopens the app; an immediate restart can beat the asynchronous settings save.

Fresh-AVD audio provisioning initially needed read/traverse permission on shell-owned fixture directories. A later real download also needed directory write permission to publish its verified files. The maintained repair and its narrow fixture scope are in [Fixture directories need write access too](../audio_On_A_Device.md#fixture-directories-need-write-access-too); `install_audio.py` owns that setup. Finish installation before provisioning. A `run-as` denial on `/storage/emulated/0` alone is not a faithful probe of the app's own storage namespace.
