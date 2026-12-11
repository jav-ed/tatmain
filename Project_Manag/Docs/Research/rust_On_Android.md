# Rust on Android

Checked 2026-10-26 against the primary sources below. Research only; no language migration or dependency adoption is decided.

Current binding choice, 2026-10-29: the owner [kept handwritten JNI](../Decisions/rust_Interop.md) for Android and deferred the UniFFI comparison below. The [reusable crate guide](../Architecture/Rust_Integration/adding_Crates.md) owns the next agent's workflow. The research does not override that choice.

## Current support

- Rust supports Android targets, including ARM64 and x86-64, with the standard library and cross-compilation using the Android NDK: [Rust target support](https://doc.rust-lang.org/rustc/platform-support/android.html).
- Android supports Rust for native operating-system components: [AOSP Rust introduction](https://source.android.com/docs/setup/build/rust/building-rust-modules/overview). Google's 2025 account describes its growth as an alternative to C/C++, with Java and Kotlin playing complementary roles: [Rust adoption](https://blog.google/security/rust-in-android-move-fast-fix-things/). This is not evidence that Rust has replaced Kotlin for Android apps.
- Google still recommends Kotlin for Android apps; its tools, Jetpack guidance and Compose support are Kotlin-first: [Android Kotlin-first](https://developer.android.com/kotlin/first).
- Kotlin/Java code can call native libraries through JNI. Crossing the boundary has data-conversion and threading costs; Android recommends a small interface and fewer crossings: [JNI guidance](https://developer.android.com/ndk/guides/jni-tips).
- Rust-led interfaces are possible. Slint documents an Android backend, SDK/NDK setup and APK distribution: [Slint Android](https://docs.slint.dev/latest/docs/slint/guide/platforms/mobile/android/). This is a different UI stack from Compose.
- Mozilla's UniFFI generates Kotlin and Swift bindings for Rust libraries and is used in Firefox. Its README lists Kotlin Multiplatform bindings separately as third-party integrations; ordinary Kotlin support must not be assumed to cover commonMain and Kotlin/Native: [UniFFI](https://github.com/mozilla/uniffi-rs). Binding generation does not remove native packaging work.

## Assessment for Tatmain

The subsequent [search profile of 2026-10-26](search_Profiling.md) measures the candidates below. Translation cache/index churn is reproduced; the desktop Arabic highlight workload is much smaller. That measured evidence supersedes the source-only ranking where it is more specific.

The later [Kotlin cache/allocation fix](translation_Search_Optimization.md) provides the optimized comparison baseline. The original two-million-unit budget in the dated source audit below describes the pre-fix implementation.

Keep Kotlin Multiplatform and Compose as the default. A Rust library is a reasonable candidate for an isolated computation-heavy component, or to reuse an existing Rust implementation, when measurements or capability justify the added native builds and interface. This is an engineering recommendation, not a performance result measured in this app.

Rust's native execution and lack of a garbage collector can help particular workloads, but language choice alone does not establish faster screens, lower battery use or better search. A Rust integration needs platform builds, packaging, error and cancellation mapping, and device measurements. It retains the same Android permission and lifecycle obligations.

## Source audit, 2026-10-26

The owner asked which existing parts could benefit, with no code changes. This is source inspection and resource counting only: no tests, build, device profiling or Rust benchmark was run. The recommendations below describe candidates, not established speedups. Only this research note was extended for the audit.

| Area | Evidence in the current sources | Assessment |
| --- | --- | --- |
| Installed-translation search | `TranslationIndex.search` scans all passages for every requested word. `TranslationSearch` loads sources sequentially under a mutex and retains at most 2,000,000 UTF-16 code units, including text and keys. Eviction or an oversized source can require reloading, verifying, parsing and folding on later queries. Work already runs on `Dispatchers.Default`, with cancellation checks. | Strongest candidate to measure. A Rust-owned compact index could help throughput or retained memory, but changing index/cache design in Kotlin is the first comparison. A straight language port leaves repeated work intact. |
| Arabic search highlighting | `ArabicHighlight.alignLetters` uses a full quadratic move matrix with two integer cost rows. It runs when shown/search word counts differ; the ordinary path matches word positions. `ArabicHitRow` computes highlights in composition and remembers them for that row. | Best small computation kernel to consider if profiling attributes stalls to it. Precomputed mappings, caching and background work are alternatives before an FFI boundary. Preserve tie-breaking and exact imported-text offsets. |
| Arabic search and city lookup | `SurahListScreen` invokes the full Arabic scan inside `remember`; `PrayerPlaceScreen` invokes `PlaceIndex.search` inside `remember`. City keys are already prepared once, with a ranked scan and early exit when rank zero fills. The tracked city resource currently has 34,145 place rows and 1,445,002 bytes. | Scheduling and indexing candidates first. Moving a synchronous call to Rust still blocks composition until it returns. No measured Rust justification for the present corpus. |
| Recitation catalogue | `QuranRepository.recitationPacks` calls `RecitationPacks.packsOf` once per reciter, and each call splits the entire catalogue into lines. The tracked ayah catalogue has 4,159,341 bytes, 49,896 lines and eight reciter headers. Parsing is already off the main thread and requested after Ready. `DownloadCenter.finishCatalogue` then registers the packs and checks disk state. | Plausible allocation/startup-followup work, but parse-once or per-reciter lazy construction in Kotlin is the clearer first improvement. Rust alone does not eliminate repeated splitting, Kotlin pack objects or filesystem checks. |
| Quran loading and translation parsing | `QuranRepository.loadQuran` loads both display scripts plus the separate search source once, off the main thread. Text parsers split lines; the Nastaleeq parser first builds a JSON tree. | Consider streaming or allocation reduction only if cold-start profiling identifies this stage. A Rust parser returning all strings to Kotlin still pays for the display objects and boundary conversion. No current migration case. |
| Audio | Android uses ExoPlayer/Media3; the unverified iOS adapter uses AVQueuePlayer. `AyahTimes.ayahAt` is a binary search; clipping is delegated to each platform player. | Keep the existing platform adapters. There is no custom decoder or DSP loop to accelerate by porting the controller. Future custom signal processing is a separate workload. |
| Downloads and integrity | `KtorFileFetcher` streams into disk using a reused 64 KiB buffer. `DownloadStore` streams file hashing through Okio `HashingSource`; the bundled-text helper also delegates SHA-256 to Okio. | No evidence of a hand-written expensive Kotlin crypto/compression engine. Measure transfer, hashing, receipts and filesystem costs separately before changing language. |
| Passage image export | Compose records a graphics layer; Android writes PNG through `Bitmap.compress` on `Dispatchers.IO`. Export is bounded to 20 ayat and 1080 by 8192 pixels, about 34 MiB for a maximum-sized RGBA bitmap before additional allocations. | Memory deserves device measurement. A Rust PNG encoder alone does not remove the render/readback bitmap or text shaping, and a copied buffer can increase peak memory. |
| Prayer times, calendar and personal data | Prayer-month work computes one month at a time; Umm al-Qura uses table lookup and binary search over year starts. Notes and collections go through SQLDelight queries and transactions. | No observed need for a Rust implementation. Preserve correctness and platform integration; evaluate larger batch or analysis features separately if they exist later. |

### Where the evidence lives

- [Translation engine](../../../shared/src/commonMain/kotlin/com/example/quran/core/search/translation/TranslationIndex.kt), [cache and source sequencing](../../../shared/src/commonMain/kotlin/com/example/quran/core/search/translation/TranslationSearch.kt), [source loading](../../../shared/src/commonMain/kotlin/com/example/quran/viewmodel/Translations.kt), and [matching/source contract](../Decisions/translation_Search.md).
- [Arabic alignment](../../../shared/src/commonMain/kotlin/com/example/quran/feature/surahlist/search/ArabicHighlight.kt), [Arabic result rendering](../../../shared/src/commonMain/kotlin/com/example/quran/feature/surahlist/search/ArabicHitsSection.kt), and [search scheduling](../../../shared/src/commonMain/kotlin/com/example/quran/feature/surahlist/SurahListScreen.kt).
- [City scan](../../../shared/src/commonMain/kotlin/com/example/quran/core/prayer/place/PlaceIndex.kt), [city-screen call site](../../../shared/src/commonMain/kotlin/com/example/quran/feature/prayer/place/PrayerPlaceScreen.kt), and [city resource](../../../shared/src/commonMain/composeResources/files/places/cities.tsv).
- [Repository and catalogue loading](../../../shared/src/commonMain/kotlin/com/example/quran/core/data/QuranRepository.kt), [repeated catalogue splitting](../../../shared/src/commonMain/kotlin/com/example/quran/core/download/kinds/RecitationPacks.kt), and [pack registration/readiness](../../../shared/src/commonMain/kotlin/com/example/quran/core/download/install/DownloadCenter.kt).
- [Android audio](../../../androidApp/src/main/kotlin/com/example/quran/audio/ExoPlayerAudioEngine.kt), [iOS audio adapter](../../../shared/src/iosMain/kotlin/com/example/quran/AvQueueAudioEngine.kt), and [timing lookup](../../../shared/src/commonMain/kotlin/com/example/quran/core/audio/timing/AyahTimes.kt).
- [Streaming transfer](../../../shared/src/commonMain/kotlin/com/example/quran/core/download/transfer/KtorFileFetcher.kt), [streaming integrity](../../../shared/src/commonMain/kotlin/com/example/quran/core/download/install/DownloadStore.kt), [image limits](../../../shared/src/commonMain/kotlin/com/example/quran/feature/reader/share/CardWords.kt), and [Android PNG output](../../../androidApp/src/main/kotlin/com/example/quran/ShareImage.kt).
- [Prayer-month calculation](../../../shared/src/commonMain/kotlin/com/example/quran/core/prayer/schedule/PrayerMonth.kt), [calendar lookup](../../../shared/src/commonMain/kotlin/com/example/quran/core/calendar/count/UmmAlQuraCount.kt), and [personal-data queries](../../../shared/src/commonMain/kotlin/com/example/quran/core/personal/SqlPersonalData.kt).

### Evidence required before adoption

Measure Android cold and warm search with different installed-source counts, first-hit and total-result latency, cancellation responsiveness, allocation/GC and peak resident memory. Attribute Arabic-result frame stalls to scanning, alignment or text layout separately. For catalogue work, separate parsing from registration and filesystem readiness checks. Compare a better Kotlin implementation with an isolated Rust prototype only after identifying the dominant cost, including boundary conversion and packaging in the comparison.

Any Rust index must remain derived data. Return source IDs, references and exact UTF-16 ranges to Kotlin; show only the verified imported text. Preserve matching, highlight and cancellation contracts and descriptive hard errors. Semantic retrieval is a separate unadopted feature: the [synthetic engine investigation](../Investigation/Search/linker_Search.md) does not prove a speed or quality benefit for the shipped N5 path.

## UniFFI comparison, 2026-10-29

The owner initially proposed a UniFFI comparison, then chose to [retain handwritten JNI](../Decisions/rust_Interop.md) on the same date. The following is retained research for a deferred comparison, not an active prototype task or a completed build/benchmark. Keep the existing JNI artifacts and Kotlin default. The [ARM64 phone test](../Investigation/Rust_Delivery/Validation/linker_Validation.md) remains deferred by the owner; this investigation does not resume it.

UniFFI describes a Rust API and generates the language bindings. Its main expected benefit here is reducing handwritten bridge and ownership code while reusing Rust from Kotlin and Swift. Packaging, ABI compatibility, source-preserving ranges and measured performance remain our responsibility. Ordinary upstream Kotlin support is JVM/Android; it does not by itself establish a callable KMP `commonMain`/Kotlin/Native API. Sources: [UniFFI guide](https://mozilla.github.io/uniffi-rs/latest/), [upstream README](https://github.com/mozilla/uniffi-rs).

| Candidate | Verified upstream distinction | Comparison role |
| --- | --- | --- |
| Current handwritten JNI | Existing project boundary returns bounded primitive arrays with explicit handles/errors. | Retained current Android approach and measured bridge baseline. |
| Released upstream UniFFI | Kotlin uses JNA; the tagged v0.32.1 changelog dated 2026-09-08 includes an aarch64 Kotlin checksum fix. | Deferred released-generator candidate; pin the crate, bindgen and generated ABI together before any future build. |
| Upstream Kotlin/JNI generator | Listed as experimental under Unreleased; separate generator/runtime requirements. | Deferred optional comparison, pinned to a reviewed commit if resumed. Do not report it as the released JNA backend. |
| Gobley | A third-party UniFFI/KMP integration supporting Android/JVM and Kotlin/Native; JVM uses JNA, Native uses cinterop. | Deferred KMP candidate; assess commonMain integration and build compatibility if that investigation is resumed. |

The released-backend and experimental-backend distinction comes from the [Kotlin integration guide](https://mozilla.github.io/uniffi-rs/latest/kotlin/gradle.html), [tagged changelog](https://github.com/mozilla/uniffi-rs/blob/v0.32.1/CHANGELOG.md), [current changelog](https://github.com/mozilla/uniffi-rs/blob/main/CHANGELOG.md) and [JNI generator README](https://github.com/mozilla/uniffi-rs/blob/main/uniffi-bindgen-kotlin-jni/README.md). Upstream's claimed JNI benchmark improvements are not measurements of Tatmain.

For KMP, [Gobley's repository](https://github.com/gobley/gobley) and [binding plugin documentation](https://gobley.dev/docs/next/gradle-plugins/uniffi/) establish the advertised targets and JVM/Native transport distinction. A klibs.io search did not identify a Gobley package/version to pin; its indexed [Ubique alternative](https://klibs.io/project/UbiqueInnovation/uniffi-kotlin-multiplatform-bindings) is a different project and reports UniFFI 0.28.3 support. Do not substitute its coordinates or infer compatibility with our Kotlin/AGP versions. No generator/plugin version is adopted by this note.

Gobley's [cross-compilation guidance](https://gobley.dev/docs/cross-compilation-tips/) also calls out the JNA native dependency for 16 KiB Android pages. Audit that library and its APK packaging independently of the Rust engine. Our existing engine's static alignment check does not establish the suitability of a newly added JNA runtime.

### Deferred comparison scope

Use the same pinned milli source/features, original corpus identities, derived index inputs and 26 existing cases for each boundary. Start on the available host, then an owned Android emulator; ARM64 phone execution stays deferred and iOS runtime still needs a Mac. No new search semantics or UI renderer is needed to compare bindings.

- Verify identical result IDs/digests/UTF-16 ranges before timing. Preserve imported text and attribution in Kotlin. Keep correctness comparisons between bridges separate from milli versus Kotlin matching differences.
- Measure cold library initialization, open/reopen, complete query conversion/latency, allocations/GC and resident memory. Include a boundary-only bulk-transfer case to distinguish conversion cost from native search work. Compare natural generated records/sequences and a compact bulk representation separately; do not hide boxing/serialization cost.
- Measure added base APK/native runtime bytes and optional engine-pack bytes separately. Check whether generated loading can use our authenticated private absolute path, reject a mismatched generated ABI and leave Kotlin usable without the optional engine.
- Exercise descriptive error propagation, explicit close/use-after-close, concurrent access and cancellation semantics. Async support alone does not establish that cancelling Kotlin stops a native search. Keep upstream error/query text redacted in evidence.
- Prove R8 runtime behavior on Android and retain only the required binding names. Include JNA's own ABI/page-size requirements. Generated Swift/Kotlin/Native source is preparation; it is not an iOS build/run result.

If this comparison is resumed, assess measured overhead, release reliability, optional-delivery fit and maintenance cost. It does not determine whether milli should replace Kotlin or whether Compose should change. The current owner decision is to keep JNI and make that approach reusable for other crates; the generated-binding investigation remains deferred.
