# Device check: recitation streaming

Use this workflow for actual provider transport, the Android temporary cache, offline reuse and corruption rejection. The [A7 decision](../../../Decisions/recitation_Streaming.md) owns scope, source permissions, cache policy and dated results. These commands do not establish audible quality, physical-device performance or iOS support.

## Common case

Compile and retain an explicit APK with the established build helpers. Then start only the owned AVD and install that artifact. Do not reuse a mutable build-output filename for native evidence.

When another operation owns the emulator, `compile.py --wait-ready 600` or `offscreen.py --wait-ready 600` queues for both the shared lock and an emulator-free slot. The lock is released between checks while a device is present. The limit is 600 seconds; this option never stops another device, starts overlapping Gradle work or bypasses the 4 GiB available-RAM guard. Without it, the existing immediate refusal remains. Use it instead of `--wait-lock`, which waits only for the lock.

For a multi-step native inspection, `uv run .agents/skills/app-skills/Code/Device/Session/lease.py --avd Tatmain_A8 --hold-seconds 1800` in an interactive terminal reserves the same lock through boot and inspection. Wait for its `native_slot_ready` receipt before using the device. Send `stop` on that terminal's stdin to finish; EOF/expiry also stops only the named AVD and releases the lock. Do not run Gradle inside that reservation. This avoids accidentally borrowing another task's already-running AVD, which the ordinary boot helper reports without matching its name. The generic lease moved from Streaming to Session with Refac during A4 so other native checks share the same owner.

```sh
uv run Code/Development/Device_Checks/Streaming/audit.py catalogue \
  --apk Scratch/Audit/Streaming/Artifacts/streaming-debug.apk --reciter mp3quran.221 --surah 112
uv run Code/Development/Device_Checks/Streaming/audit.py status \
  --apk Scratch/Audit/Streaming/Artifacts/streaming-debug.apk --reciter mp3quran.221 --surah 112 \
  --device emulator-5554 --out Scratch/Audit/Streaming/before.json
uv run .agents/skills/app-skills/Code/Device/audio_session.py Scratch/Audit/Streaming/online.json \
  --device emulator-5554 --seconds 20 --tag TatmainStream
uv run .agents/skills/app-skills/Code/Device/audio_session.py Scratch/Audit/Streaming/online.json --summarize
```

Enable `log.tag.TatmainAudio` and `log.tag.TatmainStream` as `DEBUG` only for the observation; retain their previous values and restore both afterwards. A trace records only pinned audio lengths, source hosts and native positions. The observer still requires real native snapshots; adding a tag does not invent playback evidence.

`Streaming/conditions.py begin RECEIPT --device emulator-5554` saves both diagnostic properties and the owned AVD's Wi-Fi/mobile-data settings before enabling diagnostics. Use the same receipt with `offline`, `online` or `cellular`, then `restore`. Cellular turns Wi-Fi off and mobile data on; verify the app's reported route rather than assuming those settings prove a physical carrier. It refuses a different device/AVD and never changes the host network. Preserve the receipt; do not overwrite the pre-inspection values. After choosing a voice, wait for **This is your reciter** and allow the existing debounced settings save to finish before force-stopping to open another route.

Use the ordinary app's Play action with the selected reciter. Capture the actual player and its download state. Compare status before/after: a stream must not create that original in the installer-owned `Audio/` tree. For a long recording, prove playback advanced with only a partial temporary cache; for a short recording, wait for `cache_verified` before checking offline reuse. Restore connection/system settings after each temporary condition.

`Streaming/summary.py RECORDING.json... --out NEW_REPORT.json` derives compact native state/position bounds from the existing observer. Missing sessions stay missing; the report alone makes no pass claim. For a per-ayah voice, `audit.py ... --surah 112 --ayah 1` reads its exact original from the APK's ayah catalogue. For a timed whole-surah source, `status` also checks any completed temporary timing response against its pinned size/hash.

## Cache size check (the byte-flip integrity check was removed on 2026-11-01)

The recordings are the providers' and carry no hash, so the app holds them by length alone and cannot see a changed byte of the same length. The earlier `audit.py corrupt` command, which flipped one byte of a cached blob and expected the cache to be rejected, therefore tested something the app no longer promises, and it was removed. What stays checkable is the length: `status` lists the temporary `.v3.exo` blobs with their sizes, and a blob that is not complete (shorter than the pinned length) is fetched again by playback. `status --verify-installed-original` compares the size of an installed original with the pinned one.

## The listening cache in the downloads center (verified 2026-10-29)

The downloads center shows the size of the listening cache and clears it. To prove it on a device:

1. **Use the `Tatmain_A8` emulator** (`emulator.py start Tatmain_A8`). The `Pixel_8a` one had 95 to 98 percent of its data partition used and `adb install` failed with "Requested internal only, but not enough space".
2. **Check the network first.** The emulator can be left with Wi-Fi off by an earlier offline check (`ping` says "Network is unreachable"). `adb shell svc wifi enable; adb shell svc data enable` brings it back; restore what a check changed.
3. **Stream a surah that is not installed.** An installed recording (`Audio/<folder>/NNN.mp3`) plays from the file and never touches the cache, and the "Hear a short recitation" sample does not use the cache either. Al-Kurdi (`mp3quran.221`) had 1 and 112 to 114 installed on this AVD, so 111 (591,524 bytes) and 90 (2,019,685 bytes) streamed. Open it with `--es start_route reader:111:1`, tap "Listen to this surah", and with `log.tag.TatmainStream` at DEBUG the log shows `provider ... host=cdn.mp3quran.net` and then `cache_verified`. The `.v3.exo` file in `cache/recitation-audio/<n>/` is committed when the recording is complete (a short file shows up after about a second, a 2 MB one too).
4. **Open another page without killing the playing service:** `adb shell am start -n com.javedab.tatmain/com.example.quran.MainActivity --activity-clear-task --es start_route downloads`. A force-stop would stop the playback; a plain `am start` ignores the route while the activity lives.
5. **Read the cache from the shell:** `adb shell run-as com.javedab.tatmain find cache/recitation-audio -type f -name '*.exo'` (debug builds). After Clear only the empty `*.uid` marker is left, which is why the app counts `.v3.exo` files and not the folder.

Result: with 2.0 MB cached and a recording playing at 50.4 s, tapping Clear emptied the cache, the row said "Empty", playback went on (53.3 s one second later, 56.5 s five seconds later) and the log held no crash or player error.

## Failures

The audit refuses another APK, an unknown recording, malformed catalogue metadata, a non-emulator mutation, a running app, a different cache path or bytes that do not match the original. Investigate those facts; do not weaken the guard to make a case run.

The payload count is a filesystem snapshot of `.v3.exo` files, including a fragment that may still be open/partially written; it excludes the native index/database. It is not an inventory of committed cache ranges, a peak-storage measurement or wire-traffic accounting. Observe after Stop closes the writer for a persisted-payload comparison. `status --verify-installed-original` additionally requires and hashes the named existing permanent original against the APK's pin; it never changes it.

**ADB boundary, verified 2026-10-27:** `exec-out` passes native arguments directly, so quoting an already separate pathname makes the quote characters part of that pathname. Its exit status also did not expose a failed remote `test` on the owned Android 14 emulator. Installed-byte hashing therefore passes the validated path directly and checks the exact byte count/hash. Private cache commands use `shell -T` with a quoted `sh -c` command, preserving binary bytes and the real remote exit status. An absent cache is valid before first use; a failed inspection must never be treated as absence.

**Media3 retry boundary, verified 2026-10-27:** the exact cached Media3 1.11.1 class and [official policy reference](https://developer.android.com/reference/androidx/media3/exoplayer/upstream/DefaultLoadErrorHandlingPolicy) distinguish minimum error-propagation count from the loader's retry decision. `DefaultLoadErrorHandlingPolicy(0)` still returns a retry delay for an ordinary `IOException`. Explicit recovery needs `getRetryDelayMsFor` to return `C.TIME_UNSET` and no alternative-source selection. The corruption case must show the original integrity problem, no provider attempt, and no PLAYING snapshot; an invalidated cache followed by an automatic network failure is not a pass.

When done, restore the diagnostic properties and network/font/viewport settings, stop only the owned AVD, and record the exact artifact and limitations in the A7 decision. The shared Gradle guard protects other work; do not stop an unrelated emulator to obtain a build slot.
