# Rust integration in the app

Use this branch when evaluating a Rust crate for the Kotlin app, building a native Android component, or handing proven native work to another agent. These are this project's own Rust notes; portable tool instructions stay with the `coding` and `android-cli` skills. A successful native kernel does not establish that every app feature benefits from Rust.

**Current choice, 2026-10-29: keep handwritten JNI for Android.** The [owner's decision](../../Decisions/rust_Interop.md) owns the reason and scope. Use [adding another crate](adding_Crates.md) for the reusable workflow and working source examples. UniFFI/Gobley comparison is deferred; Kotlin/Compose and the current search default remain in place. JNI does not supply the iOS adapter.

Rust support in Android is established. The [AOSP introduction](https://source.android.com/docs/setup/build/rust/building-rust-modules/overview) covers native OS components, while the [Rust Android target documentation](https://doc.rust-lang.org/rustc/platform-support/android.html) confirms NDK cross-compilation and standard-library support. For this app the experiment is Kotlin calling a native Rust library through JNI. Per-crate mobile compatibility, bindings and product fit are the things to prove. Sources rechecked 2026-10-27.

## Common path

1. Read the existing feature contract and identify the capability or measured cost. Keep the working platform implementation until a comparison supports replacement. For audio and sensors, assess which work belongs to Android/iOS APIs and which calculation/storage work belongs in a reusable crate.
2. Pin the crate and its transitive dependencies. Inspect the actual source for mobile support, required C/C++ libraries, runtime network/model requirements and licences. A Kotlin SDK for a server is not an embedded engine.
3. Build an isolated native artifact before adding Gradle, JNI or UI wiring. Use the prototype runner's `--help`; generated binaries, input packs and logs belong in ignored Scratch. Keep imported Quran/translation files unchanged and authoritative. Index keys are disposable derived data.
4. Measure the whole boundary: preparation/import, reopen, native computation, conversion, cancellation/error behavior, storage and memory. Compare against the optimized Kotlin path with identical source identities and query inputs. Report changed matching/highlighting separately from speed.
5. Add application bindings only after the native experiment supports the choice. A shell executable and a persistent pipe establish different proof from a packaged JNI library, Kotlin/Native iOS adapter or a physical phone.

The current experiment is a pinned milli library, separate from the application build. Its code is under `Code/Development/Milli_Prototype/`; `uv run Code/Development/Milli_Prototype/run.py --help` lists supported operations. Do not treat the Meilisearch server binary or a server benchmark as mobile evidence.

## Navigation

- [Adding another crate](adding_Crates.md): the common path from a pinned dependency to a thin JNI adapter, full-boundary comparison, packaging choice and reproducible evidence; includes source pointers, lifecycle/error rules and a starting file layout.
- [Android native builds](android_Builds.md): the verified host toolchain, target installation, NDK wrapper configuration and dependency gotchas; use for setup and build failures.
- [JNI boundary detail](Detail/jni_Boundary.md): developer background only; open when changing handles, error propagation, primitive-array results or Unicode/source projection. Normal build/run use does not require it.
- [Deferred UniFFI research](../../Research/rust_On_Android.md#uniffi-comparison-2026-10-29): released JNA versus experimental JNI, KMP/Gobley fit and a possible future comparison. The owner retained JNI; this is not the active implementation plan.
- [Prototype evidence](../../Investigation/Search/milli_Prototype.md): the project's measured engine results, exact source/version provenance, reproduction workflow and current limits. Keep numbers there, rather than copying them into these notes.
- [Engine limitations and remedies](../../Investigation/Search/milli_Limitations.md): read before changing retrieval semantics or proposing a milli fork. Covers existing filter/candidate paths, source limits, the corpus audit and the next bounded proof; it does not claim equivalence is solved.
- [Rust UI framework assessment](../../Research/rust_Ui_Frameworks.md): Dioxus, Leptos/Tauri, coexistence with Compose, dated primary sources and the device evidence still needed. Read before proposing a UI migration; an engine result cannot establish renderer quality.
- [Source-owned optional delivery](owned_Delivery.md): run the separate Android pack proof while Kotlin stays default; routes to real download/offline evidence, own-host/GitHub options, trust protocols and the remaining production boundaries. Read before adapting the asset downloader or proposing a background crate installer.

The owner authorised a future handoff to the chat titled `tasks` after a usable Rust path is demonstrated. During the current proof, do the prototype and documentation work here; do not start unrelated streaming, caching or compass changes merely because Rust is available.
