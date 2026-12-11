# Device check: reviewed adhan openings

Use `Code/Development/Device_Checks/Adhan/` for exact emulator fixtures and native MediaPlayer observations. The [app playback record](../../../Azan/Adhan/adhan_Playback.md) owns source-specific results, artifact hashes and limits. Source listening, real transport, native decoding and an actual scheduled call are separate proofs.

## Workflow

Compile with `Code/Build/compile.py --apk` while the emulator is stopped and wait for its process to exit. Run the APK audits, then start the owned AVD and use `Code/Device/build_and_run.py --no-build --device SERIAL`. Never overlap Gradle and the emulator.

If another workflow might replace the normal build output, keep an explicit audit copy in Scratch and pass the same path to all APK audits, `build_and_run.py --no-build --apk PATH --device SERIAL` and `fixtures.py --apk PATH`. The installer refuses an explicit artifact combined with a new build or `--shrunk`. Since 2026-10-27 its build branch also delegates to the shared bounded Gradle guard; it must never compile beside an emulator.

Use `uv run .agents/skills/app-skills/Code/Build/retain_apk.py androidApp/build/outputs/apk/debug/androidApp-debug.apk Scratch/Audit/TOPIC/ARTIFACT.apk` after the build exits. The reusable helper replaces manual copies: it checks the source before/after a bounded-memory copy, publishes only matching read-only bytes atomically, refuses existing output paths and restricts retained copies to this repository's disposable audit tree. Its printed identity is artifact evidence, not a package audit or a claim of a clean source tree.

Verified 2026-10-27: an explicit audited 84-voice APK installed through that path and matched the fixture tool's installed-package hash. A controlled invocation of the installer's build branch while the owned AVD ran failed at the emulator guard before Gradle/install; an ambiguous `--apk` without `--no-build` failed argument validation before device access. Neither check interrupted playback or another workflow.

The 91-voice run exercised `retain_apk.py`: its 26,733,658-byte copy matched all three package audits, had mode 0444, and a repeat to the existing output failed before writing. `Device/adb_tools.py` now owns the installed single-APK hash comparison for both installation and adhan fixtures; the installer confirmed the exact 91-voice artifact after Android CLI returned. This small helper extraction changes no app or audio bytes.

## Legacy image and byte verification, 2026-10-27

The pinned legacy image/owned AVD were prepared with the installed standard tools, without replacing an existing AVD:

```sh
android --sdk=/home/jav/Progs/Android sdk install system-images/android-24/google_apis/x86_64
avdmanager create avd -n Tatmain_Adhan_API24 -k 'system-images;android-24;google_apis;x86_64' -d pixel_8a
uv run .agents/skills/app-skills/Code/Device/emulator.py start Tatmain_Adhan_API24 --wait-lock 300
```

Android CLI's preset creator exposes no pinned-API flag in this installed version; native `avdmanager` supplies that specific setup. Its help prints usage with exit 1, and creation emitted an SDK XML-version warning but completed with exit 0. The image is Android 7.0/API 24 revision 27; host paths stay with the javPc environment page of the `app-skills` skill. The CLI's plain log initially showed only the source URL; the growing `.sdk/arch/*.part` file established transfer progress before the successful extraction. Do not mistake that sparse log for a stalled download.

This image has **no `sha256sum`**: a direct call exited 127. The previous installed-package checker discarded that command's error and indexed an empty output. `Device/adb_tools.py` now checks `pm path` explicitly and streams the one installed APK with `adb exec-out cat`, hashing its actual bytes on the host. The same `remote_file_sha256` serves the adhan fixture tool. It quotes remote paths, reads at most 64 KiB at a time, bounds input to the expected positive size (at most 256 MiB), enforces a 60-second deadline, and rejects command errors, extra or missing bytes and hash mismatches. It makes no whole-file memory copy and substitutes no weaker digest. Fixture existence probes also check command status.

The actual installed **100-voice APK** and all three selected fixture files matched on API 24. A different explicit 96-voice APK failed at the installed-size bound, and an expected byte count one greater than the installed file failed at EOF. Neither negative check wrote device data or accepted an identity. [The app record](../../../Azan/Adhan/adhan_Playback.md#proof-still-owed) owns the platform limits. Existing original/receipt guards remain in force.

On this older image, `capture_page.py`'s requested 375-dp viewport was letterboxed inside a physical 1080×2400 PNG. Do not treat those PNG dimensions as the logical viewport or crop the evidence to hide it. Subsequent interactions used the restored approximately 411-dp viewport. Restore the recorded diagnostic property and check the actual AVD name before stopping the explicit owned serial; never stop an unrelated emulator to make a check pass.

## Fixture and observer commands

```bash
uv run Code/Development/Device_Checks/Adhan/fixtures.py \
  --device emulator-5554 --apk androidApp/build/outputs/apk/debug/androidApp-debug.apk \
  --voice makkah-2013 --voice malmo-2012 \
  --report Scratch/Audit/Adhan/fixtures.json
adb -s emulator-5554 shell setprop log.tag.AdhanPlayback DEBUG
uv run Code/Development/Device_Checks/Adhan/observe.py \
  Scratch/Audit/Adhan/playing.json --device emulator-5554 --seconds 15
uv run Code/Development/Device_Checks/Adhan/observe.py \
  Scratch/Audit/Adhan/playing.json --summarize
```

The fixture tool refuses phones, unknown voices, changed existing bytes and an installed APK that differs from the explicit audited artifact. It stops the app, verifies held/device SHA-256 and lengths, writes matching receipts last and leaves the app stopped. It proves no network download. Existing recordings/receipts must match; no silent replacement is made.

Start observation before the explicit preview, inspect native screens before further interactions, then use Stop and observe again. Keep a fresh output path for every recording. The observer retains service/audio/MediaPlayer snapshots and the filtered last 300 diagnostic lines; offline summary reports observations without inventing audible quality. Native adhan uses MediaPlayer, so the separate Media3 `audio_session.py` is not its evidence source.

## Verified tooling findings, 2026-10-26

- The agent accidentally attempted emulator startup during compilation. The child was stopped through `adb emu kill`; the APK later completed. Both helpers now use the same `/tmp/quran-gradle.lock`: startup holds it through boot, and Gradle rejects ready **or offline** emulator entries. A deliberate startup attempt while the real compile held the lock failed before launching a child. `emulator.py stop` also includes offline entries; previously it skipped them. The final verification run started after compilation completed and stopped cleanly.
- Nested device commands insert `Code/` on `sys.path` and import `Device.adb_tools`; importing `adb_tools` directly from that path failed before device use.
- `logcat -t 300` limits all system traffic before tag filtering and dropped an older app start. The observer now filters the adhan tag first, then retains the last 300 lines locally.
- Restore an empty diagnostic property with `adb -s SERIAL shell 'setprop log.tag.AdhanPlayback ""'`. A host-empty argument disappeared when adb rebuilt the remote command and produced usage instead. The correctly quoted restore passed before the final AVD stop.
- The AVD's `-no-audio` means native player advancement cannot establish sound quality. Do not claim actual alarms/focus/Doze from a preview. Full-height shared-sheet content also overlapped the status bar while scrolling; the app quality backlog owns that follow-up.
