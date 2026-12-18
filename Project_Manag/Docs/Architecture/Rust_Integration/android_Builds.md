# Building Rust for Android

Use this page to prepare the native toolchain and diagnose cross-builds. It records verified setup facts from the milli experiment on 2026-10-27. Runtime and performance proof belongs to the linked experiment, and must be stated separately from target installation or compilation.

## Setup checked on javPc

`rustc 1.98.1 (48a229cea 2026-09-01)` and Cargo `1.98.1 (797e8a9bc 2026-08-05)` were already installed through rustup. NDK `29.0.13846066` was already installed in the Android SDK. Resolve the SDK through `app-skills/Code/machine.py`; never embed a second host-specific SDK path in a new script.

The Android standard libraries were added successfully with:

```sh
rustup target add --toolchain 1.98.1 x86_64-linux-android aarch64-linux-android
rustup target list --installed --toolchain 1.98.1
```

Targets belong to each toolchain. During ARM64 validation, default stable already had them, but the named pinned toolchain failed with E0463/missing `std`. The delivery builder now selects/preflights 1.98.1 explicitly (2026-10-27). Target installation supplies Rust's standard library. C/C++ build scripts and final linking still need the Android NDK. The prototype's `Tools/native.py` supplies the compiler environment from the SDK; do not retype a second cross-build recipe when extending that runner.

For target `x86_64-linux-android` or `aarch64-linux-android`, use NDK wrappers `<target>24-clang` and `<target>24-clang++`, plus `llvm-ar`, from `toolchains/llvm/prebuilt/linux-x86_64/bin`. API 24 is the prototype's native minimum, not a change to the app's SDK configuration. The runner sets `CC_<underscored_target>`, `CXX_<underscored_target>`, `AR_<underscored_target>` and `CARGO_TARGET_<UPPER_UNDERSCORED_TARGET>_LINKER`. Compiler wrappers include the target/sysroot; setting only rustup's target is insufficient.

## Dependency facts learned

- A path dependency does not make the upstream workspace's root `[patch.crates-io]` apply to the consuming project. The prototype repeats milli's patched heed source at its own Cargo root, seeds the lock from upstream, and commits its resulting lock. `--locked` is required after resolution.
- The exact Meilisearch source is pinned and checked clean before builds. Since 2026-11-18 no clone is kept in `Repos/meilisearch` (the shared one in `Installations` is at the latest state, not the pin); recreate the pinned clone with the commands in [External reference repos](../../Setup/repos_List.md) before a build, and keep it at the recorded revision. A moving local checkout is not a dependency pin by itself.
- Do not enable milli's `lmdb-posix-sem` on Android. The initial x86-64 build compiled but failed while opening storage, before importing records. The pinned LMDB implementation uses named `sem_open` in that configuration; [bionic's implementation](https://android.googlesource.com/platform/bionic/+/master/libc/bionic/semaphore.cpp) returns `ENOSYS`. The prototype now selects that feature only outside Android and uses LMDB's default pthread mutexes on Android. The evidence page owns the subsequent runtime outcome. Never repair this by disabling database locks, and do not copy a desktop LMDB lock file onto Android: rebuild from the verified derived pack.
- A lexical-only caller still builds milli's unconditional Candle/tokenizer and workspace dependencies. Avoid inferring binary/RAM size from the top-level API or from disabling HTTP. Measure the linked artifact.
- Runtime offline proof is separate from downloading build dependencies. Linux `unshare --user --map-root-user --net true` succeeded here; the comparison runner applies that network namespace to the actual native/Kotlin processes, with two shared CPU cores and alternating run order.

## Owned emulator comparison

Compile and prepare the harness with the emulator stopped. `uv run Code/Development/Milli_Prototype/run.py dex` converts the standalone harness through the installed D8; this is not a release APK or R8 check. Start the owned Pixel_8a through the existing `app-skills/Code/Device/emulator.py`, then use the prototype's `android --device SERIAL` operation. It pushes only a dedicated shell folder, builds the index on-device, verifies airplane mode and disabled WiFi, then restores both connectivity settings in `finally`. WiFi transitions are asynchronous, so the runner waits up to ten seconds for the requested state rather than assuming `svc` has completed.

The cross-build links the selected NDK's `libc++_shared.so`. The runner stages that exact runtime beside the Rust library and supplies `LD_LIBRARY_PATH`; it is an additional shipping dependency, not part of the Rust `.so` byte count. An explicit ABI/AVD check guards staging and cleanup. Use the prototype's `cleanup --device SERIAL` before retrying a failed import, since index creation refuses an existing folder. Stop only the owned emulator when finished.

## Related work

- [ARM64/release operations](../../Investigation/Rust_Delivery/Validation/arm64_Release.md): use `Validation/run.py --help` for cross-build/static checks and the separate non-debuggable host. The owner deferred native phone execution on 2026-10-27. Reuse this chat's attached `codex/arm64-release` worktree and verified artifacts; do not infer runtime success from compilation, R8 mapping or ELF alignment. The shared guard waits for both lock availability and ADB emulator unregistration. An isolated RELRO LOAD may end within a page; use the checked auditor rather than an unconditional RELRO-end modulus test.
- [Prepared product installation](../../Investigation/Rust_Delivery/Validation/product_Install.md): the main app was updated in place. Its exact source/artifact and safe installer are separate from the Rust host; no repeat installation is needed for unchanged bytes.
- `uv run .agents/skills/app-skills/Code/Build/lock_status.py` reports the shared execution-lock PID, repository script and validated owning chat ID when provided, without printing arbitrary arguments/secrets or changing any operation. Use it when a build queues; an open/waiting process is not necessarily the lock holder (verified 2026-10-27).
- Kotlin/R8 packaging (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/Codecs/brotli_Delivery.md`): the installed-host follow-up owns compiler compatibility, the pinned AGP compiler route, dictionary/JNI keep rules and why shrinking this debug component does not prove a full product release.
- [Rust integration](linker_Rust_Integration.md): normal evaluation and adoption path, including where application bindings and device proof fit.
- [Prototype evidence](../../Investigation/Search/milli_Prototype.md): exact build outcomes, failures and runtime measurements. Consult it before claiming support for an ABI or engine.
