# Device check: catalogue preparation

The [A4 record](../../../Assets/Reciters/catalogue_Startup.md) owns scope, source identities, measurements and limitations. This workflow measures production Android catalogue construction, streaming-source registration and installed-state restoration, with no audio transfer or text-content inspection. It is cold-process emulator evidence; phone release performance remains separate.

Compile with the emulator stopped and retain a named APK. Reserve the shared native slot with `uv run .agents/skills/app-skills/Code/Device/Session/lease.py --avd Tatmain_A8 --hold-seconds 1800` in an interactive terminal, then install only the retained artifact with `build_and_run.py --no-build --apk APK --device SERIAL`. Wait for installation and its installed-byte verification to finish before observing.

```sh
uv run Code/Development/Device_Checks/Catalogue/observe.py \
  --apk Scratch/Audit/Catalogue_Startup/Artifacts/before.apk \
  --into Scratch/Audit/Catalogue_Startup/Android_Before_Paired \
  --device emulator-5554 --samples 2 --keep-open
```

The helper refuses an unknown APK, another AVD, reused output, malformed/out-of-order phase records or changed receipt/staging inventory. It enables `TatmainCatalogue` only for observation and restores its previous value. It retains exact APK/catalogue hashes, the counts and each phase's monotonic duration, native logs and before/after receipt identities. Staged payloads are compared by size/modification time, not hashed in bulk. It never reads personal settings, Quran text or audio payloads. No OS cache is cleared; later samples can benefit from warm filesystem/JIT state. Do not describe these as cold-OS measurements or subtract adb/UI-driver overhead to invent an interaction time.

**Verified guard correction, 2026-10-27:** startup atomically republished the identical empty queue. The first observation stopped for its changed timestamp; inspection confirmed the same zero bytes and SHA-256, with every other entry unchanged. Retain that failed evidence. Metadata records now use their exact content hash and length as identity; staged/payload files still include modification time. Do not ignore a changed queue/receipt hash.

`--keep-open` leaves the last successful profile for a separate `device.py texts`/`shot` and visual inspection. Inspect every PNG before further interaction. The observer takes no screenshots and does not interpret pixels as timing proof. Its total process-to-prepared time includes launch and polling; the production phase durations are separate. `--timeout` bounds one sample to 30..300 seconds. Retain failures rather than accepting an incomplete set of phases.

Send `stop` to the lease terminal when finished. Only that AVD stops; no Gradle run belongs inside its lease. Before/after runs require identical catalogue hashes, the same AVD and inventory, the same build variant and diagnostic setup. A faster result with changed inputs is not an optimization result.

Compare completed retained runs with:

```sh
uv run Code/Development/Device_Checks/Catalogue/compare.py \
  --before Scratch/Audit/Catalogue_Startup/Android_Before_Paired \
  --after Scratch/Audit/Catalogue_Startup/Android_After \
  --jvm-before Scratch/Audit/Catalogue_Startup/Jvm_Before \
  --jvm-after Scratch/Audit/Catalogue_Startup/Jvm_After \
  --out Scratch/Audit/Catalogue_Startup/comparison.json
```

It verifies phase medians against raw samples, catalogue counts/hashes and native inventory before calculating reductions. Keep both debug artifacts; their installed-byte verification is part of observation, not inferred from a mutable build filename. The lease now waits for its owned serial to disappear after the kill acknowledgement before releasing the shared slot, avoiding a shutdown/next-boot race.
