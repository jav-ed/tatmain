# Optional Rust search delivery

The owner asked on 2026-10-27 to keep Kotlin as the default and make milli optional. The later clarification prefers a source-owned installer and our hosting over Play Feature Delivery, with GitHub as a possible mirror. The current investigation is therefore the [source-owned Android delivery proof](../Investigation/Rust_Delivery/linker_Rust_Delivery.md), not a Play dynamic-feature implementation.

Readers do not need Rust, Cargo or rustup. We compile selected crates for the device ABI on a build host. Optional delivery concerns the resulting native library/dependencies and compatible search data. Source availability supports audit and reproducibility; it does not make a phone execute downloaded Rust source.

## Read the owning page

- [Delivery options and control](../Investigation/Rust_Delivery/options_And_Control.md): own hosting/GitHub, native/data/source/APK/Wasm formats, TUF candidates and current platform/store constraints. This owns the source-backed comparison.
- [Installed-app proof](../Investigation/Rust_Delivery/native_Pack_Proof.md): actual execution status, base-only APK contents, HTTP transfer, app-private loading, offline restart, measurements and limitations. Do not infer an outcome from the existence of prototype source.
- [Pack protocol](../Investigation/Rust_Delivery/module_Protocol.md): authenticated payloads, index readiness, explicit engine selection and the production lifecycle/update work still open.
- [Rust delivery skill](../Architecture/Rust_Integration/owned_Delivery.md): operational path for the next agent; routes to evidence instead of copying it.
- [milli engine evidence](../Investigation/Search/milli_Prototype.md): speed, storage, JNI costs and matching differences. Delivery does not settle search quality or approve replacement.

## What belongs in the app

The application still has its existing shared/Android/desktop Gradle modules, with Kotlin search. The delivery experiment is separate under `Code/Development/Milli_Delivery/`; it adds no production module, Play SDK, download UI or engine switch. An isolated component proof does not establish release/R8 integration, physical-device fit or iOS delivery.

The existing [DownloadStore](../../../shared/src/commonMain/kotlin/com/example/quran/core/download/install/DownloadStore.kt) is useful for verified content/data and saved progress. Its shared asset paths and receipts are not native-library trust rules. Executable delivery needs its own authenticated metadata, private storage, supported adapter and explicit lifecycle, even if transfer primitives are reused later.

Both engines must resolve exact imported text and attribution. Engine availability and the reader's selected mode are separate states. Missing optional code must leave default Kotlin usable; an explicitly selected native mode that fails must return a clear error without a hidden Kotlin result. The production choice, consent and progress design remain separate work, inshallah.

Bundled native code with optional data remains the simpler cross-platform alternative. The owner has not selected a production updater, a Wasm engine, an APK split system or a Rust UI migration. The [UI framework assessment](rust_Ui_Frameworks.md) owns that last question.
