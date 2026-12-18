# Translation search and Arabic highlighting profile

Measured on javPc on 2026-10-26 at the owner's request, before changing the implementation. App sources, imported text, translations and matching rules are unchanged. Only standalone profiling tools and documentation were added.

This page records the original baseline. The subsequent [Kotlin cache/allocation fix and paired comparison](translation_Search_Optimization.md) owns the current implementation and its measured improvement; Arabic highlighting remains unchanged.

## Finding

The current multi-source translation search has a reproducible cache/indexing problem. Each of the eight measured sources individually fits the 2,000,000-character budget, but no two fit together. Sequentially cycling through the sources evicts the previous index before its next query can reuse it. Every repeated three- or eight-source query reloads and reindexes every source. The dominant app allocation/CPU site is search-key folding, rather than the final substring scan.

This also reproduces with the app's exact four bundled sources, not just the expanded installation scenario: 20 repeated queries caused 80 source loads. The bundled transliteration accounts for 2,230,139 characters, exceeding the retention budget on its own, so its index is never retained. The other three bundled sources cannot fit together either. The desktop bundled-four repeat median is 172 ms, with about 202 MB allocated per query.

Arabic highlight alignment is much smaller on the desktop workload. It does not currently justify a Rust port. Android emulator observations are reported separately below; neither runtime establishes phone frame timing.

## Method and scope

The [profiling tools](../../../Code/Development/Search_Profiling/readme.md) compile the unchanged production parsers, translation engine, Arabic scan and Arabic highlighting with Kotlin 2.4.21, coroutines 1.11.0 and the existing Android/JVM NFKD adapter. `joinRanges` is extracted verbatim from its containing file to avoid unrelated quick-jump/UI dependencies. The app's Gradle project and installed app are not modified or launched.

The isolated compiler uses JVM target 1.8 and no Compose compiler plugin; Android dex is produced with D8's release mode, not R8. This preserves the functions and algorithms but is not a claim of byte-for-byte equivalence to the app's optimized release binary.

Ten original files are individually checked against the tracked asset manifest before their exact bytes are copied into ignored Scratch: the two Arabic source files and eight translations (`en.sahih`, `de.bubenheim`, `ur.jalandhry`, `en.pickthall`, `en.yusufali`, `fr.hamidullah`, `tr.diyanet`, `ru.kuliev`). All 6,236 references participate in the Arabic profile. Query words for Arabic come from the imported search keys at runtime; no Quran text or derived query string is stored in results or written into code.

A separate run uses the generated app resource index's exact bundle: `de.aburida`, `en.sahih`, `en.transliteration` and `ur.jalandhry`, with the same two Arabic inputs (six verified input files). It uses the same unchanged compiled source subset. Its first-source measurements are German, while the expanded run's first source is English; compare their complete four- and eight-source workloads, not language-dependent single-source query counts.

The translation workload cycles ordinary single-word, multiword and no-match user queries. It reports first-use observations, isolated read/parse/index/scan stages, repeated queries on the same engine, loader counts and an already-parsed-text control. All runs keep the production cache budget and 50-hit limit. Desktop repeated translation groups use 20 samples; a separate 12-sample JFR run supplies attribution only. Arabic row distributions cover the full corpus; worst-matrix and 50-hit batches use 20 repeated samples.

The harness's disk loader uses ordinary local file reads, Java SHA-256 and strict UTF-8, then calls the production parser. This is not a measurement of Compose resource loading or the exact Okio download-store adapter. The preloaded-text control removes this loader entirely while retaining the production index/cache behavior.

## Desktop results

OpenJDK HotSpot 24.0.2, 12 available processors, 128 MiB initial / 512 MiB maximum heap. No JFR instrumentation in this timing table. The host is shared with other work; clocks and CPU contention were not controlled.

| Workload | Median | p95 | Median allocated bytes per sample |
| --- | ---: | ---: | ---: |
| Repeated query, one source | 3.95 ms | 5.87 ms | 1.94 MB |
| Repeated query, exact four bundled sources | 172.26 ms | 235.46 ms | 201.85 MB |
| Four bundled sources, text already parsed | 209.00 ms | 241.94 ms | 151.71 MB |
| Repeated query, three sources | 184.71 ms | 273.75 ms | 151.84 MB |
| Repeated query, eight sources | 462.22 ms | 714.19 ms | 410.74 MB |
| Eight sources, text already parsed and held in memory | 475.54 ms | 586.38 ms | 334.68 MB |
| Verify/read one English source, warm filesystem | 4.75 ms | 7.24 ms | 3.61 MB |
| Parse that source | 5.13 ms | 12.63 ms | 3.12 MB |
| Build its search index | 50.87 ms | 54.44 ms | 34.44 MB |
| Scan its existing index, depending on query case | 1.92–7.37 ms | 2.51–11.68 ms | 0.16–1.99 MB |

Allocation numbers are cumulative allocation traffic during a sample, not retained heap, RAM usage or peak RSS. The process reclaims those objects. Host-load variation is material: an earlier 12-sample exploratory run measured eight-source repeat median 308 ms, versus 462 ms in the final 20-sample run. Cache load counts and allocation magnitudes were consistent; absolute latency should not be treated as a device forecast.

The first source in a fresh JVM process took 385 ms once; a new one-source engine later in the same process took 62 ms once. These are single observations, not distributions or cold-storage measurements.

### Why repeated search stays expensive

| Sources | Repeated queries | Source loader calls |
| --- | ---: | ---: |
| One | 20 | 0 |
| Three | 20 | 60 |
| Eight | 20 | 160 |
| Eight, already parsed text | 20 | 160 returns of existing objects |
| Four bundled sources | 20 | 80 |
| Four bundled sources, already parsed text | 20 | 80 returns of existing objects |

Measured per-source retention accounting ranges from 1,533,674 to 1,822,371 UTF-16 code units; `en.sahih` accounts for 1,681,336. These are the engine's own text-plus-key accounting values, not byte sizes. The 2,000,000-unit budget therefore retains only one of these sources. The already-parsed control still rebuilds all eight indices and allocates about 335 MB per query, which isolates the dominant issue from file reads and parsing. Its wall time is within shared-host variation of the disk-backed case; it is not evidence that file reads make search faster.

Source ownership: [cache loop](../../../shared/src/commonMain/kotlin/com/example/quran/core/search/translation/TranslationSearch.kt), [index construction and scan](../../../shared/src/commonMain/kotlin/com/example/quran/core/search/translation/TranslationIndex.kt), [folding](../../../shared/src/commonMain/kotlin/com/example/quran/core/search/translation/SearchFold.kt), and [reader/source cache](../../../shared/src/commonMain/kotlin/com/example/quran/viewmodel/Translations.kt).

### Allocation and CPU attribution

In the separate JFR run, `SearchFoldKt.appendSearchKey` is the largest app-attributed allocation site, about 8.99 GB of sampled allocation weight across the complete diagnostic workload. It also leads app CPU execution samples (674); the key-building callback has 297 samples, versus 37 attributed nearest to the translation scan and 26 to Arabic alignment. The recording contains 232 garbage collection events.

JFR sampled allocation weights are estimates across an intentionally repetitive workload, not an exact per-query measure. Samples outside the app were retained as `outside_app`; they were not assigned to folding. Per-character temporary strings in `appendSearchKey`, combined with repeated indexing, are the clear next place to inspect after cache reuse is addressed.

## Arabic highlighting

The current corpus selects the word-position path for 5,873 references and letter alignment for 363. Its largest alignment matrix has 302,496 cells at reference 2:282. The harness uses the production folding/highlight functions and reports references and numbers only.

| Desktop workload | Median | p95 |
| --- | ---: | ---: |
| Ordinary path, full-corpus row distribution | 0.0063 ms | 0.0168 ms |
| Alignment path, full-corpus row distribution | 0.110 ms | 0.582 ms |
| Largest matrix, 20 repeat measurements | 1.94 ms | 3.27 ms |
| Highlight all first 50 hits, three frequent query cases | 0.89–1.25 ms | 1.34–1.62 ms |
| Arabic full-corpus substring scan, those cases | 1.08–1.57 ms | 1.79–2.66 ms |

The single full-corpus alignment pass had a maximum of 4.25 ms. These distributions mix references of different sizes, whereas the largest-matrix measurements repeat the same input. The 50-hit batches include more highlight work than a screen necessarily composes at once. None includes text layout, drawing or actual frame deadlines. The [composition call site](../../../shared/src/commonMain/kotlin/com/example/quran/feature/surahlist/search/results/ArabicHitsSection.kt) still matters if a phone frame trace identifies stalls; no threading or caching change was made.

## Android ART check

The separate harness runs on the owned headless Pixel_8a emulator, Android 14 / API 34, x86-64, with four processors exposed. No physical phone was connected. It runs under `app_process` without a release APK, R8, a release compilation profile or an app UI. These component measurements can corroborate repeated work; their absolute times do not establish real-phone latency or jank. Android translation groups use eight samples.

| Expanded-set Android ART workload | Median | p95 | Median allocated bytes per sample |
| --- | ---: | ---: | ---: |
| Repeated query, one source | 14.35 ms | 57.66 ms | 1.57 MB |
| Repeated query, three sources | 2,148.58 ms | 2,821.76 ms | 138.07 MB |
| Repeated query, eight sources | 5,494.28 ms | 7,868.50 ms | 369.94 MB |
| Eight sources, already parsed text | 2,518.95 ms | 3,213.03 ms | 287.74 MB |
| Ordinary Arabic row, corpus distribution | 0.0109 ms | 0.0410 ms | Not sampled per row |
| Alignment Arabic row, corpus distribution | 0.0902 ms | 0.5038 ms | Not sampled per row |
| Largest Arabic matrix, repeated | 2.18 ms | 2.45 ms | 0.35 MB |

The eight-source ART run made 64 loader calls for eight repeated queries, including 64 returns of already parsed objects in the control. ART's first 50-hit highlight batches were about 1–2 ms at the median. The single alignment corpus pass had a 7.34 ms maximum, so these results do not prove the absence of frame stalls on a phone. The very large translation times are measurements of this unoptimized shell/emulator environment, not release app predictions.

The separate exact-bundle ART run reproduced 32 source loads for eight four-source queries. Its repeated four-source median was 1,846.19 ms (p95 2,492.46 ms), with 181.56 MB median allocation. With all four texts already parsed, it still requested all four on every query and measured 694.61 ms median (p95 1,217.37 ms), with 130.12 MB allocation. Largest-matrix Arabic highlighting had median 1.84 ms and p95 1.93 ms in this run. Its ordinary/alignment row medians were 0.0068/0.0543 ms, with alignment p95 0.321 ms.

ART group timings are not a stable scaling curve: for example, its earlier three-source group was slower than its later four-source group. Compilation state, run order and shared-host activity are uncontrolled. This strengthens the case for treating loader counts, repeated work and allocation traffic as the portable findings, and for a controlled physical-device benchmark before making a release latency claim.

## Recommendation

Address translation index reuse and its allocation cost in Kotlin before considering Rust. Do not simply retain the entire translation catalogue without a memory plan. Compare a persistent or more compact derived index, and source/key ownership that avoids repeated folding, while preserving source identity, Unicode matching, exact highlight offsets, cancellation and descriptive hard errors. The imported files remain authoritative and unchanged.

Keep Arabic highlighting unchanged until a physical-device trace shows it matters. A Rust port is not supported by the current evidence. The search field's existing 150 ms pause is outside all timing tables, and no end-to-end typing/scrolling or battery result is claimed. [Android's guidance](https://developer.android.com/topic/performance/benchmarking/microbenchmark-overview) distinguishes component measurements from profiling; [Macrobenchmark](https://developer.android.com/topic/performance/benchmarking/benchmarking-overview) is the route for full user interactions.

## Integrity and tooling notes

The full existing asset verifier reported 22 pre-existing unregistered image files in Home_Photographs and Prayer_Figure, not changed Quran or translation files. Those assets and the manifests were left untouched. Profiling is restricted to independently verified text inputs (ten for the expanded run and six for the bundled run, with overlap); no global asset pass is claimed.

The standalone harness compiled successfully with the repository compiler. Its first added-control compile caught an invalid trailing-lambda constructor call in the profiling code; that was corrected without changing production code. D8 from installed build-tools 36.0.0 emitted Kotlin-metadata rewriting warnings against Kotlin 2.4.21 but produced the standalone dex; this is tooling evidence, not a release packaging check. No new compiler/SDK/dependency was downloaded. Unit/UI suites and a full app build were not run.

Raw timing JSONL, source fingerprints, compile/D8 logs and the JFR recording live under ignored `Scratch/Profiling/Search/`; the exact-bundle run is under `Scratch/Profiling/Search_Bundled/`. The [durable numeric evidence](search_Profiling_2026-10-26.json) contains both complete result sets, input/source fingerprints and JFR attribution. The final verification passed for all ten expanded-run inputs and all six bundled-run inputs, their copies and the compiled production sources. Both emulator runs were cleaned from their dedicated temporary folder and the owned emulator was stopped.
