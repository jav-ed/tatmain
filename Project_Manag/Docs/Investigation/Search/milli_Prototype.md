# Offline milli prototype

The owner authorised an isolated Rust milli prototype on 2026-10-27, compared against the optimized Kotlin search while keeping the current application search in place. **The engine now works offline through JNI on Linux and Android ART. It is not an equivalent replacement for current substring search.** It includes a standalone JNI harness and native CLI, outside the application build. No adoption, application packaging or UI change is implied. Milli is Meilisearch's internal engine library; this experiment does not bundle the Meilisearch HTTP server.

## Source and boundaries

The prototype uses the existing clean Meilisearch source at `731937cf5231e3e9ebbb858b94f65f9469b0f494` (workspace 1.55.0), exposed through the registered `Repos/meilisearch` reference. Its Cargo root preserves the upstream heed patch and a pinned lock file. The standalone CLI calls milli directly; it does not start the HTTP server, use embeddings or load a model.

The Kotlin harness links the fingerprint-checked optimized production engine and parsers. It imports exact manifest-verified translation bytes, then exports only disposable search keys, source/reference IDs and source-text digests into ignored Scratch. Published text is never rewritten, placed in fixtures, sent to an external service or stored in the native index. Kotlin resolves returned IDs to the authoritative imported text.

The exact bundle has four sources and 24,944 source/reference records, tested with 26 query cases. The expanded set has eight sources, 49,888 records and 46 cases. Queries include the previous ordinary word/multiword/absent cases, two ordinary spelling mistakes, and mechanically selected source-token, prefix and inside-word cases. Derived keys/query strings stay in Scratch and are absent from durable reports. These diagnose lexical behavior; they are not reviewed religious relevance judgments or semantic-search quality evidence.

## What the comparison means

Both backends start with the same parsed source objects in a fresh JVM. The Kotlin engine uses its current eight-million-unit index cache. Milli searches a persistent index created from those same Kotlin-derived keys. Its import is a separate measured cost; skipping that work on later queries is an architectural difference, not proof of a language-only gain.

Two milli configurations require every query term. `strict` disables typo tolerance and uses canonical source/reference ordering. `ranked` enables typo tolerance and relevance criteria, with canonical ties. Neither configuration promises the app's arbitrary substring matching. Result counts, source/reference sets, order and highlight ranges are compared explicitly.

Milli returns byte bounds in its stored keys. Rust validates UTF-8 boundaries and converts them to UTF-16. The diagnostic Kotlin adapter uses the production `SearchText` projection to resolve original clusters, checks key/source digests and returns the exact imported text. Private-field reflection is confined to the experiment; it is not a proposed shipping API. The timed JNI call uses one primitive array, including IDs and ranges, then Kotlin resolves the original offsets/text. Separate untimed diagnostic calls require the compact result and source/key/range fingerprints to agree for each query case. Native computation and the complete JNI/Kotlin path are both measured.

Desktop runs disable networking through an unprivileged network namespace, pin both backends to the same two CPUs and alternate fresh-process order. Android runs use an owned Pixel_8a x86-64 emulator, Android 14/API 34, with airplane mode enabled and WiFi disabled. Both settings were restored, the dedicated shell folder removed and the emulator stopped afterwards. All uploaded native artifacts and derived inputs are SHA-256 checked on-device before use; Kotlin checks original source bytes during parsing.

There are two rounds per runtime/corpus, with Kotlin/strict/ranked order then its reverse, three complete warmup cycles and 20 samples per case on desktop or eight on Android. Native source/key/offset diagnostics run separately from timed compact calls. Query timings distinguish native computation from the complete JNI/Kotlin path and original-offset projection. JVM/ART allocation counters cover managed work only. Resident-memory and disk-index costs are reported separately; a virtual LMDB mapping size is not RSS. OS caches remain warm and the host is shared. The application's 150 ms input pause and rendering are outside this component measurement.

## Reproduce

Reusable Android setup and dependency gotchas belong to the [Rust integration skill branch](../../Architecture/Rust_Integration/linker_Rust_Integration.md). The experiment's runner is `Code/Development/Milli_Prototype/run.py`; `--help` lists its operations. Build dependencies need network access, while runtime search is evaluated offline. The optimized production baseline is committed as `e7d3253`; the baseline profiler reconstructs the pre-fix engine independently from its recorded revision and verifies its source hashes.

```sh
uv run Code/Development/Milli_Prototype/run.py build
uv run Code/Development/Milli_Prototype/run.py prepare
uv run Code/Development/Milli_Prototype/run.py profile --samples 20 --rounds 2
uv run Code/Development/Milli_Prototype/run.py compare
uv run Code/Development/Milli_Prototype/run.py verify
uv run Code/Development/Milli_Prototype/run.py prepare --expanded --output Scratch/Investigation/Milli_Prototype/Eight
uv run Code/Development/Milli_Prototype/run.py profile --output Scratch/Investigation/Milli_Prototype/Eight --samples 20 --rounds 2
uv run Code/Development/Milli_Prototype/run.py compare --output Scratch/Investigation/Milli_Prototype/Eight
uv run Code/Development/Milli_Prototype/run.py build --target x86_64-linux-android
uv run Code/Development/Milli_Prototype/run.py dex
uv run .agents/skills/app-skills/Code/Device/emulator.py start
# Set SERIAL and SESSION from the start output.
uv run Code/Development/Milli_Prototype/run.py android --device "$SERIAL" --samples 8 --rounds 2
uv run Code/Development/Milli_Prototype/run.py compare --runtime android
uv run Code/Development/Milli_Prototype/run.py cleanup --device "$SERIAL"
uv run .agents/skills/app-skills/Code/Device/emulator.py stop --session "$SESSION"
```

`prepare --reuse-profile PATH` explicitly reuses a fingerprint-checked production profiler jar; otherwise preparation compiles it. `--expanded` prepares the eight-source corpus in a separate output folder. An existing index requires `profile --reuse-index`, which checks its corpus identity. Binaries, Cargo output, copied inputs and raw logs stay under `Scratch/Investigation/Milli_Prototype/`; production modules and their Gradle configuration do not depend on this tool.

## Query results

Compare identical complete results before interpreting latency. The table aggregates per-case medians across both rounds, restricted to positive cases with equal total, first-50 ordering, exact imported text and highlight fingerprint. Milli timings include JNI, primitive-array decoding and Kotlin projection to the original text.

| Corpus/runtime | Equal positive cases | Optimized Kotlin | Strict milli including JNI/projection |
| --- | ---: | ---: | ---: |
| Four sources, desktop | 7 | 1.782 ms | 1.588 ms |
| Eight sources, desktop | 13 | 32.113 ms | 1.525 ms |
| Four sources, Android ART | 7 | 4.749 ms | 2.265 ms |

The bundled desktop difference is modest and smaller than variation seen between rounds. The eight-source result is much stronger, but Kotlin is beyond its eight-million-unit cache and reconstructs unretained indexes; milli retains the whole persistent index. That is a useful architectural result, not an isolated Rust-versus-Kotlin language comparison. A persistent Kotlin/SQLite index or Rust port of the same current matcher remains a distinct comparison.

For one identical ordinary positive case, Android found the same 143 records and first-50 ranges: Kotlin measured 4.767/4.732 ms across the two rounds, versus 1.893/1.797 ms for milli including JNI/projection. Native computation alone measured 1.194/1.115 ms. The difference between core and total includes conversions and Kotlin highlighting work, not only the JNI call overhead. No physical-phone speedup is established.

The tempting ordinary-query aggregates include different workloads: desktop bundled Kotlin/strict/ranked measured 1.665/0.576/0.630 ms; expanded desktop 32.196/0.736/0.887 ms; Android bundled 3.979/0.928/1.116 ms. They include absent queries and changed candidate sets and must not be advertised as equivalent speedups.

### Matching differences

- Strict milli matches 10/26 complete fingerprints for the bundled set and 16/46 for eight sources, including empty results. Ranked milli matches only the absent case in each set. Canonical tie ordering does not restore substring semantics.
- All four bundled and all eight expanded inside-word target candidates disappear in both modes. For the bundled second ordinary query, Kotlin returns 88 records and strict milli 70. The multiword case returns one Kotlin record and zero strict-milli records. Ranked matching also changes hit sets and some ranges.
- The two typo queries return zero Kotlin records, but ranked milli returns 143/70 bundled and 454/129 expanded candidates. Each first-50 result contains the expected ordinary anchor token in its derived key. This demonstrates typo lookup, not reviewed Quran-domain religious relevance.
- Native key/source checks and compact-versus-diagnostic result/range checks passed for every query case in both modes on both runtimes. Published text and translation attribution remain resolved from the original Kotlin source objects. Arabic highlighting code remains unchanged.

## Import, storage and memory

| Cost | Bundled desktop | Expanded desktop | Bundled Android |
| --- | ---: | ---: | ---: |
| Derived index import | 2.424 s | 5.923 s | 3.480 s |
| Import process peak RSS | 310,876 KiB | 384,736 KiB | 258,804 KiB |
| Index allocated bytes after import | 66,854,912 | 129,286,144 | 67,121,152 |

The stripped JNI library is 24,634,816 bytes on Linux, 24,779,080 on Android x86-64 and 21,672,504 on Android ARM64. The x86-64 probe additionally stages the NDK's unstripped `libc++_shared.so` at 9,009,536 bytes. That runtime can undergo further release packaging/stripping; these are measured standalone artifacts, not APK download sizes or proven incremental application costs. No dependency-size optimisation was attempted. Milli's unconditional workspace/Candle/tokenizer dependencies still compile even when the caller does no inference.

Fresh-process first-query samples exclude the common verified source parse. Bundled desktop Kotlin took 445.6/468.0 ms to construct and search its fresh in-memory indexes. Strict milli took 29.8/25.5 ms after 14.6/9.1 ms of native load/open/settings work; its earlier 2.424 s import is separate. On Android, Kotlin's first queries took 138.6/133.6 ms, and milli's 9.2/8.0 ms after 6.9/4.4 ms of open work. These single observations are not a cold-flash or startup distribution and do not make import free.

Bundled desktop managed allocations per ordinary query were about 73 KB for both Kotlin and strict milli; native heap allocations are not included. Whole-process RSS was approximately 170–182 MiB across the bundled JVM runs, with no established memory win. Android Kotlin RSS was 136–145 MiB versus 154–161 MiB for strict milli. Its ART allocation counters are coarse and do not measure the native heap. A persistent index therefore saves repeated construction time while adding disk and native-memory costs. Import used a separate native process; a shipping in-process import's complete app peak remains unmeasured.

## Build and validation evidence

The standalone Kotlin harness compiled against fingerprint-checked optimized production classes; D8 produced a standalone dex. Linux, Android x86-64 and Android ARM64 release CLI/JNI artifacts built successfully. The fresh ARM64 target build took 8m 34s with two Cargo jobs; no ARM64 runtime or physical-phone check was run. The Android x86-64 comparison built its index on-device rather than copying a desktop LMDB environment. The application Kotlin/Android/desktop compile and compiled-but-unrun regression sources are recorded with the [baseline fix](../../Research/translation_Search_Optimization.md). No ordinary unit or UI suite was executed.

The first Android configuration compiled but could not open storage with `lmdb-posix-sem`. The pinned LMDB source calls named `sem_open`, which [Android bionic](https://android.googlesource.com/platform/bionic/+/master/libc/bionic/semaphore.cpp) implements as `ENOSYS`. Restricting that feature to non-Android targets and using Android's default pthread locks allowed fresh import and JNI queries to complete. A failed import leaves its directory behind: the runner now diagnoses an existing index before upload and requires explicit cleanup before retrying. No locks were disabled. Both connectivity settings restored correctly after failed and successful runs.

The first Rust compile caught charabia's unconstrained allocator generic on `TokenizerBuilder::new()`. A named mutable `TokenizerBuilder::default()` gives the byte-vector allocator and keeps the builder alive while the matcher borrows it. Later CLI-only OS errno diagnostics left the measured Linux JNI library byte-for-byte identical; its hash is checked against the comparison evidence. These fixes live only in the prototype; the shared reference clone is unchanged.

The [durable numeric evidence](milli_Prototype_2026-10-27.json) preserves complete result fingerprints, numeric ID/range records, query digests, source/compiler/artifact provenance, per-case median/p95/max timings, import and memory costs. Identical result sets are stored once under `result_sets_by_corpus[metadata.data_sha256][fingerprint]`. Canonical numeric IDs are local to a corpus: deduplicating by result fingerprint alone incorrectly conflates the four- and eight-source mappings, even when the returned source identities agree. All 26 bundled result fingerprints agree between desktop and Android for every backend in both rounds. Post-query desktop index allocation was 66,879,488 bytes bundled and 129,310,720 bytes expanded, slightly above the after-import table. Regenerate the archive after all three comparisons with:

```sh
uv run Code/Development/Milli_Prototype/run.py archive --destination Project_Manag/Docs/Investigation/Search/milli_Prototype_2026-10-27.json
```

## Decision boundary

Keep the optimized Kotlin search in the application. Milli now has genuine offline JNI proof and typo capabilities, and its persistent index helps the larger corpus. It also changes matching, adds significant artifacts/storage and still lacks application ABI packaging, supported projection APIs, cancellation/lifecycle integration, R8/release checks, physical-device energy/thermal measurements and iOS proof. No search screen or Gradle dependency was changed.

The later [limitations investigation](milli_Limitations.md) examines existing `CONTAINS` support, facet truncation and ways to recover complete substring candidates without assuming a settings-only fix. The source/length audit is not another engine benchmark. Optional compressed delivery is separately proved in the delivery investigation.

On 2026-10-29 the owner [retained handwritten JNI](../../Decisions/rust_Interop.md) and deferred the proposed UniFFI comparison. The [reusable crate guide](../../Architecture/Rust_Integration/adding_Crates.md) carries the approach forward. The separate [Dioxus/Leptos UI investigation](../../Research/rust_Ui_Frameworks.md) still requires its own reader/platform evidence; neither this crate's performance nor a JNI success selects the main application language or renderer.

The owner also proposed keeping both engines with Kotlin as the default. The [optional-delivery investigation](../../Research/optional_Rust_Delivery.md) separates Android on-demand native modules from ordinary data downloads and iOS constraints. It preserves that option without assuming native libraries can be installed by the current asset downloader.

Final checks on 2026-10-27 verified the original source inputs, Kotlin binaries, Rust source/lock/manifest and all three compiled native artifacts against their recorded hashes. The local Markdown target checker passed for 13 prototype/skill/setup/research pages and 101 links. `eza` and the tree counter confirmed purpose-based Kotlin/Rust/tool groups, at most seven direct files per group and every handwritten source file below 300 lines. The owned emulator was stopped; no source asset or Arabic-highlight implementation was modified. The baseline report owns the pre-existing unrelated asset-verifier image findings.
