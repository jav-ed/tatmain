# Quran app build and phone installation

**Installed successfully on the owner's phone, 2026-10-27.** This page owns the main app artifacts built alongside [ARM64 native validation](arm64_Release.md). Kotlin remains the default search. The Quran APK contains none of that optional milli engine, loader or test input provider. Exact hashes and the receipt are in the [static archive](arm64_Static_2026-10-27.json).

## Source and artifacts

Both APKs used the isolated committed baseline `505ebe8caf653440cdd8f326313e607caf9e8eb8` in `codex/arm64-release`. The primary checkout had concurrent, uncommitted audio/data/UI work; it was deliberately excluded rather than silently included in an APK claiming a known source. This installation does not claim to contain those later changes.

| Variant | Bytes | Meaning |
| --- | ---: | --- |
| Debug | 26,836,630 | Prepared, not installed in this run |
| `releaseCheck` | 10,592,146 | Installed; R8 and resource shrinking on, non-debuggable, existing development signer |

The single-worker bounded Gradle builds used the existing asset directory and reachable `https://tatmain.javedab.com` font origin. Source/input inventories matched before and after. APK signature verification and `zipalign -c -P 16 4` passed. The APK's existing AndroidX path and DataStore native libraries passed the static 16 KiB checks for their 64-bit ABIs. This checks their packaging; it is not a native Rust runtime test or a 16 KiB-kernel test.

The sizes describe complete locally prepared APK files with their current bundled assets, including multiple ABIs. The optional ARM64 download is separate and is measured only in the native evidence page. The installed `releaseCheck` uses the development key, not the owner's future production signing identity.

## What installation proved

The updater first pulled the existing base APK for signing-certificate comparison, then used an in-place `adb install --no-streaming -r`. It pulled back the installed base and matched its SHA-256 to the prepared 10,592,146-byte candidate. Signer and package UID 10397 were preserved; no uninstall, data reset or personal-file inspection was used. Activity Manager acknowledged the main activity launch, and the activity appeared resumed.

That proves the exact APK was installed and launched. It does not prove every saved-data byte, every screen or a complete visual walkthrough. A later capture showed Recents and was discarded rather than counted as application UI evidence. ADB dropped again before native testing; no Rust probe had been installed and no radios had been changed. The owner then deferred that test.

The first UID check relied on an old `dumpsys package` field absent from this Android 17 output. It stopped before changing the app. The corrected installer uses the public exact-package query `pm list packages -U --user 0 com.example.quran`. Unknown UID, mismatched signer, ambiguous package path or changed APK fails descriptively; uninstall is never a repair path in this workflow.

## Reuse the verified installer

[Validation/run.py](../../../../../Code/Development/Milli_Delivery/Validation/run.py) owns this isolated workflow. It uses the same shared lock/idle-emulator guard and bounded Gradle helper as the native experiment. From the prepared worktree:

```sh
uv run Code/Development/Milli_Delivery/Validation/run.py product --variant release --origin https://tatmain.javedab.com --wait-ready 600
uv run Code/Development/Milli_Delivery/Validation/run.py product-audit --variant release
uv run Code/Development/Milli_Delivery/Validation/run.py install --device SERIAL --variant release
```

Run `product` only for a requested new build. `product-audit` rechecks an existing artifact without rebuilding. `install` requires an explicitly selected physical device and checks the exact prepared APK, signing identity and existing package before updating. The app is already installed; deferred Rust testing does not require reinstalling it when these bytes are unchanged.

Build outputs, logs, before/after base APK copies and mapping stay in ignored `Scratch/Investigation/Milli_Delivery/Validation/Product`. No phone serial or personal screen capture is retained in the committed archive. Reused cache/reference and sibling asset symlinks in the worktree were treated as read-only inputs; the links do not impose filesystem read-only permissions. Root-anchored `/Repos` and `/Scratch` ignore rules also cover those symlinks, while the older directory patterns remain for existing tooling.
