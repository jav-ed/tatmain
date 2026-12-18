# Installed-app native pack proof

The owner requested proof of downloading milli only when chosen and using it offline, then preferred a source-owned route over Play Feature Delivery (2026-10-27). This page owns observed delivery results. Engine performance and matching differences remain in the [milli search experiment](../Search/milli_Prototype.md).

This is the original raw/loopback run. The later compressed Caddy HTTPS proof (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/compressed_Pack_Proof.md`) owns stripping, codec sizes and real preview delivery; these historical measurements are retained rather than overwritten.

## Reproduction and boundary

The separate [runner and source](../../../../Code/Development/Milli_Delivery/readme.md) build an instrumentation APK through the installed Android SDK tools and cached Kotlin compiler. No application Gradle module, production screen or search implementation is changed. The native adapter depends on the same pinned milli core, repeats its root `heed` patch, and keeps its own lock file. App-private loading is stronger evidence than the old `app_process` shell harness; an installed debug component still does not establish a release/R8 build.

`uv run Code/Development/Milli_Delivery/run.py prepare --wait-idle 600` prepares the adapter, signed pack and base-only APK. `start`, `prove --serial SERIAL`, `cleanup --serial SERIAL --stop` and `archive` complete the workflow. The serial is explicit, and the runner refuses an unexpected AVD or ABI. Every phase must succeed before the runner archives a completed proof. Use `cleanup` after a failed partial run before retrying; do not delete any other application's data.

The server listens only on host loopback and the app reaches it through an ADB reverse tunnel. Transfers are counted by the server. Before offline queries, the runner stops that server, removes the tunnel, enables airplane mode, disables WiFi and requires the app to observe no active network. It force-stops the APK before each action, records PID/UID, and compares all native query fingerprints after restart. Thus an airplane-mode checkbox alone cannot hide continued access through the ADB tunnel.

The probe verifies the source identities, production parsing/projection and all 26 prior case fingerprints for each selected backend. It does not assert milli equals Kotlin; each backend must reproduce its own prior result contract. No source text or derived query strings are recorded in the proof archive.

## Observed outcome

**Passed on 2026-10-27 in an installed Android 14 / API 34 x86_64 debug APK.** The [numeric archive](native_Pack_2026-10-27.json) records ten separate process actions under app UID 10192, payload/artifact hashes, HTTP transfers and result fingerprints. There was no Play Feature Delivery or native engine code in the initial APK.

| Check | Observed result |
| --- | --- |
| Base-only installation | Kotlin reproduces all 26 baseline cases with no native module or mapped engine. Explicit native selection errors with `MISSING`. |
| Bad signature | Rejected before payload download; no native code mapped and no active pack published. |
| Corrupt native payload | Correctly signed metadata accepted, modified binary rejected by SHA-256 before native loading/publication. |
| Valid optional download | Actual HTTP transfers for the engine, C++ runtime and derived corpus. Private `System.load`, JNI registration and on-device import succeed. Kotlin stays selected. |
| Explicit native selection | All 26 ranked-mode fingerprints reproduce the prior native experiment, including verified source/key/offset projection. |
| Offline restart | Native PID 4201 is replaced by PID 4313. Server stopped, ADB reverse removed, airplane mode enabled, WiFi disabled and the app reports no active network. All 26 native results reproduce exactly. |
| Explicit Kotlin selection and removal | Kotlin reproduces its 26 cases; removal occurs in a fresh process with no mapped native engine. |
| Stale saved native selection | With the module absent, the selected native search errors with `MISSING`; selection remains native and no Kotlin result is supplied. An explicit Kotlin choice then works again. |

| Measured artifact / operation | Value |
| --- | ---: |
| Base probe APK, compressed and signed | 3,023,971 bytes |
| Optional Rust library, uncompressed | 25,678,056 bytes |
| NDK C++ runtime, unstripped | 9,009,536 bytes |
| Derived corpus input | 7,411,171 bytes |
| Successful download including signed metadata | 42,099,549 bytes |
| Private pack directory including locally built index | 108,949,504 allocated bytes |
| One on-device import, 24,944 records / four sources | 5,365.90 ms |

These are investigation artifacts, not production download-size or performance estimates. The pack directory measurement excludes the base APK and the separate copied original corpus. No compression or native-runtime stripping was evaluated. Import time is one execution, not a benchmark comparison with Kotlin. Engine matching differences remain those reported in the original search investigation.

After the run, connectivity was restored, the separate APK/data uninstalled and only the owned probe AVD stopped. The AVD definition is retained for reproduction. Original sources, their profiling copies and compiled production-source identities were verified before and after the run. No broad app test suite or UI journey was run.

## Verified development details and wrong turns

- 2026-10-27: consuming the existing Rust crate as a dependency needs a new root lock entry. Copying the old lock and running `cargo metadata --no-deps` does not update that lock. Full `cargo metadata --offline --format-version 1` resolved the new local root without updating the baseline lock; subsequent builds use `--locked`.
- 2026-10-27: the dependency's JNI module is private. A separate adapter retains its exported functions through explicit link-name references and registers them through `JNI_OnLoad`; it does not copy the registry or alter previously measured core source. This registration and the added index-import entry point both succeeded in the installed APK.
- 2026-10-27: another chat can own the shared emulator. The build guard must leave that AVD alone; `prepare --wait-idle` waits for a build window, then holds the shared execution lock across preparation. Do not bypass the project's memory policy to speed up this proof.
- 2026-10-27: the dedicated AVD was created from the already installed API 34 Google APIs x86_64 image, without a Play Store. It has its own 8 GiB data partition; no older/shared emulator data was reclaimed.
- 2026-10-27: `apksigner` consumes passwords sequentially when the same password file is specified repeatedly. Passing it for both keystore and key exhausted the file. The development PKCS12 key uses the store password, so the runner supplies the store-password file once; no password is printed or placed in a command argument.
- 2026-10-27: API 34 `pm path` returns status 1 for an absent package. The runner uses exact matching in `pm list packages` to distinguish the expected initial absence from command failure.
- 2026-10-27: comparing a file's canonical path with its uncanonical absolute path rejected a legitimate private payload. The working check resolves the trusted parent and uses `Os.lstat`/`S_ISREG` to reject a non-regular payload, then checks length and SHA-256. The failed attempts published nothing and loaded no engine; the final run proves corrupt-file rejection still works.
- 2026-10-27: SDK build-tools 36.0.0 D8 emitted Kotlin metadata warnings (maximum supported 2.2 versus newer 2.4/2.3 metadata). It still produced the dex that completed this component run. This does not establish metadata-preserving shrinking or release/R8 compatibility; the runner does not suppress the log or update the shared SDK.

## Limits still requiring a decision or proof

The follow-up (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/compressed_Pack_Proof.md`) establishes compressed internet HTTPS delivery through our existing Caddy preview. Mirror delivery, a physical ARM64 phone, other Android versions (including current Android), release/R8 packaging and 16 KiB-page devices remain separate validation. The earlier engine has an ARM64 build, but this new delivery adapter is not thereby proved on ARM64. This probe uses a debuggable APK with a large heap and test keys; no product performance conclusion follows from its import time.

Production lifecycle/update security, interrupted import recovery, cancellation, parallel searches/install, consent/progress, low-storage behavior and robust version/key management remain listed in the [protocol](module_Protocol.md). TUF, Wasm, APK split delivery and iOS delivery are source-researched options, not installed dependencies or completed mobile prototypes.
