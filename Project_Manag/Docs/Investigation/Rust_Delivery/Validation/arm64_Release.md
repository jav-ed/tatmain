# ARM64 candidate and release-like host

**Static checks passed; native phone run deferred by the owner, 2026-10-27.** This page owns ARM64 packaging and the separate obfuscated, non-debuggable component. The [Quran app installation](product_Install.md) is a different artifact. Kotlin search and Arabic highlighting are unchanged. Exact inputs and measurements are in the [static archive](arm64_Static_2026-10-27.json).

## What was built

Rust 1.98.1 cross-built the existing delivery adapter for `aarch64-linux-android`, using NDK 29.0.13846066 and its API 24 compiler wrappers. The pinned engine/lock, six original inputs and existing compiled comparison sources stayed unchanged. The native compile took approximately 3 minutes 54 seconds with cached dependencies; this is a host build observation, not phone performance.

| Artifact | Bytes | Delivery |
| --- | ---: | --- |
| Stripped ARM64 Rust engine | 22,438,024 | Optional payload |
| Stripped ARM64 C++ runtime | 1,374,336 | Optional payload |
| Derived JSONL | 7,411,171 | Optional payload; same 24,944 records and digest as the earlier comparison |
| All decoded payloads | 31,223,531 | Before on-device index construction |
| Shared-producer Brotli payloads | 8,565,055 | Separate download |
| Signed manifest and signature | 1,425 | Separate download |
| Exact candidate download | 8,566,480 | Payloads plus metadata |
| Signed release-like base host | 1,889,441 | Separate test APK, no engine/runtime/derived JSONL inside |

The reviewed shared Rust compressor produced the candidate with the existing explicit native/data flags. Its two native inputs were encoded and its unchanged JSONL output reused from the verified cache; the producer logged 123,588 ms. Every output was independently decoded and hashed before signing. This is host encoding time. ARM64 decode speed, RAM, import time, query performance and installed index/storage remain unmeasured. The transfer size is not an installed-feature size.

The candidate uses protocol 3, version 1, fixed Brotli descriptors and `arm64-v8a`. Five rejection candidates are prepared: bad signature (`SIGNATURE`), compressed hash (`PAYLOAD_HASH`), decoded bound (`DECODE_LIMIT`), encoding (`ENCODING_ALLOWLIST`) and a correctly signed wrong ABI (`ABI`). They have not been executed on the phone.

## Static checks and their limits

The copied libraries passed AArch64 machine identity, 16 KiB LOAD alignment/congruence and safe RELRO protection checks before and after stripping. JNI exports, dynamic identity and original hashes were preserved. The ELF checker was calibrated against a real AndroidX library with isolated RELRO and two faulty header-only copies: writable overlap and 4 KiB LOAD alignment were rejected. No modified copy was executed.

The first checker incorrectly required every RELRO end to be exactly page-aligned. The NDK C++ runtime and AndroidX dependency have valid isolated RELRO LOADs ending within a page. The corrected gate checks that rounded page protection covers no writable bytes outside RELRO, while recording the exact-end flag separately. Android documents this isolated-segment case in its [16 KiB guidance](https://developer.android.com/guide/practices/page-sizes). Static alignment is separate from execution on a 16 KiB kernel.

The component was compiled with Kotlin 2.4.21 and AGP 9.3.3's embedded R8 9.3.28. Global obfuscation is enabled, 15 reachable prototype classes were renamed, `debuggable` and `largeHeap` are false, and cleartext/loopback delivery is disabled. The fixed JNI declarations, instrumentation entry point, test input provider and Brotli computed dictionary names remain stable. Diagnostic projection arrays retain the narrow reflective keep rule. The archive binds the exact mapping, compiler JAR, source fingerprints and APK hash. This advances beyond the historical debuggable/non-obfuscated host; no native runtime success is inferred from it.

The APK is development-signed and retains instrumentation plus a test-only ADB-shell input provider. The planned private credential path uses `content write` stdin because `run-as` should reject a non-debuggable app. The provider checks shell UID 2000, an exact write-only URI and absence of an existing credential. Its rejection/cleanup behavior is prepared, not verified on this phone. Neither provider nor loader was added to the Quran app.

The phone inspection reported Samsung SM-S926B, Android 17/API 37, ARM64-only and 4,096-byte pages. Only the main app was installed. No native probe was installed, preview object uploaded or phone connectivity changed for this ARM64 experiment. On 2026-10-27 the owner said to leave the native test for later. The [owner check](../../../../Live_Working/Owner_Checks/on_The_Phone.md) retains that deferred work without requesting reconnection now.

## Reuse and reproduction

The runner is [Validation/run.py](../../../../../Code/Development/Milli_Delivery/Validation/run.py). Start with `--help`; use its existing outputs when hashes still match. The attached `codex/arm64-release` worktree holds the isolated committed baseline. Locate/reuse its chat attachment rather than creating another checkout or building unrelated dirty sources. Artifacts and development keys remain in ignored `Scratch/Investigation/Milli_Delivery/Validation/arm64-release`.

```sh
uv run Code/Development/Milli_Delivery/Validation/run.py native --wait-ready 600
uv run Code/Development/Milli_Delivery/Validation/run.py apk --wait-ready 600
uv run Code/Development/Milli_Delivery/Validation/run.py elf-check
uv run Code/Development/Milli_Delivery/Validation/run.py static-archive
```

`native` builds, audits, strips copies, compresses and signs. After a post-build staging failure, use `stage --wait-ready 600` to reuse the verified native output. After successful staging, use `apk` to retry packaging alone. The shared execution guard waits for both the lock and emulator unregistration; a released lock alone did not mean another chat's AVD had finished shutting down. Never stop that AVD to obtain a slot.

Rustup targets belong to each toolchain: the default stable toolchain already had Android targets, but the pinned named 1.98.1 toolchain failed with missing `std`/E0463. Install with `rustup target add --toolchain 1.98.1 aarch64-linux-android x86_64-linux-android`. The builder now selects that toolchain and checks the exact target before Cargo. See [rustup's cross-compilation guide](https://rust-lang.github.io/rustup/cross-compilation.html).

Only after the owner resumes the physical test, resolve `runtime_repo` through [internal repository paths](../../../Setup/internal_Repo_Paths.md), obtain the actual authorized phone serial, and supply the actual run date:

```sh
fnox exec -c "$runtime_repo/fnox.toml" -- uv run Code/Development/Milli_Delivery/Validation/run.py prove --device SERIAL --date YYYY-MM-DD
uv run Code/Development/Milli_Delivery/Validation/run.py device-archive
```

The runner is intended to check the five rejections, Kotlin default, private import, explicit native selection and all 26 native fingerprints in a fresh offline process; then restore connectivity and uninstall only its probe. These are pending assertions. Keep the development credential off argv, URLs, APKs and shared storage. The prepared non-debug input follows AOSP's [content command](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/cmds/content/src/com/android/commands/content/Content.java).

For an interrupted ARM64 upload, `uv run Code/Development/Milli_Delivery/Validation/run.py edge-cleanup` targets only this candidate's receipt-owned remote objects. Keep receipts until success. The root runner's `edge-cleanup --format brotli` targets the older x86 candidate instead. If the phone disconnects during a future run, inspect the failed proof and restore its phone state before retrying; remote cleanup alone is not device cleanup. `device-archive` accepts only a complete physical proof with successful cleanup. Its filename uses the actual run date; the dated static archive remains the record of today's deferral.

## Remaining decision

Physical ARM64 native loading/offline results, actual 16 KiB execution, runtime behavior under obfuscation, decoder/import memory and storage, interruption/concurrency, production update security and Quran-domain relevance remain independent gates. The next test follows the owner's availability inshallah. No module catalogue, CI deployment, public distribution or production key was introduced.
