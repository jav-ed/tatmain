# Translation search cache and allocation fix

Implemented on 2026-10-26 after the [unchanged-engine profile](search_Profiling.md). This change is confined to translation search; Arabic search/highlighting source files and imported assets are unchanged. Rust and Meilisearch are not added by this fix.

## Implementation

- The default retention budget of this study is 8,000,000 UTF-16 code units (today's value: [Native translation search](../Decisions/translation_Search.md)). The four bundled sources account for 7,293,043 units, including transliteration markup, display text and keys. This fits their complete working set while keeping a fixed cap: at most 16 MB of accounted UTF-16 payload, plus object/list overhead. The reader's own cache, current uncached source and transient allocations remain additional. This is not a measured RSS ceiling.
- A query protects its already cached requested sources for the duration of its scan. A larger-than-budget scan can still search every source, but misses cannot evict those warm sources before their next use. The cache retains a reusable subset instead of cycling through all entries. Other source sets can replace entries that are no longer protected. Sources larger than the full budget still participate without being retained.
- Retained-character accounting is updated on removal/admission rather than repeatedly summing the cache. Pack removal also decrements the accounting and preserves the previous Boolean return contract.
- Folding emits inline primitive characters instead of temporary strings per character. ASCII strings skip redundant NFKD calls, and ASCII letters/categories take a direct path. Non-ASCII decomposition, mark retention/removal, keyboard equivalence, expansions and supplementary scalar handling keep their original rules.
- Translation highlight projections use growable primitive offset arrays. ASCII single-scalar clusters avoid substring/normalizer calls; combining clusters retain their complete original ranges. Unused array capacity needs no final shrink-copy. The projection/key agreement check remains a hard error.
- The per-ayah scan uses indexed query-word checks rather than a bound function reference or word iterator for each ayah.

The existing five-file `core/search/translation` layout stays in place. No new app layer, persistence format, dependency, ranking behavior, source attribution or result-limit rule is introduced. Cache capacity remains configurable for scoped callers and synthetic cases.

## Comparison method

The profiler reconstructs the original production source bytes in ignored Scratch, requiring every byte hash to match the archived baseline evidence. It compiles the baseline and optimized versions beside the same harness, with the same compiler, runtime dependencies, verified source inputs and query workload. The checkout is never restored or reset to run the baseline.

Before reporting a speed comparison, `compare.py` requires identical fingerprints for every folded source key and the exact original result text, source IDs, references, ordering and highlight ranges. It includes the ordinary fixed query cases and source-derived queries that exercise non-English and transliteration results. No source text or derived query is logged.

Both the exact bundled four-source set and an expanded eight-source set are profiled on desktop. The bundled set is also compared on Android ART. The existing physical-phone, release-binary and full UI limitations from the baseline report still apply. The first fresh-engine observations are single samples; only repeated groups support the reported distributions.

## Desktop measurements

Both versions use the same final harness and 20 repeated queries per group. Every folded-key/result fingerprint agrees: 28 for the bundled set and 44 for the expanded set. These are exploratory measurements on a shared host, not a device-performance guarantee.

| Repeated workload | Before median | After median | Before allocated/query | After allocated/query |
| --- | ---: | ---: | ---: | ---: |
| Four bundled sources | 242.10 ms | 4.86 ms | 201.44 MB | 0.147 MB |
| Four bundled sources, text already parsed | 185.31 ms | 2.42 ms | 151.31 MB | 0.136 MB |
| Eight sources | 536.91 ms | 120.97 ms | 410.74 MB | 45.46 MB |
| Eight sources, text already parsed | 485.64 ms | 66.04 ms | 334.68 MB | 18.07 MB |

The bundled repeat median is about 50 times faster in this paired run and allocation traffic is about 99.93 percent lower. With eight sources, the median improves about 4.4 times and allocation traffic about 89 percent. These exact ratios include host variability: even unchanged read/parse control stages varied by factors of two to three between runs. Loader counts and retained-character accounting provide the stronger causal evidence.

For the bundled set, 20 repeated queries go from 80 loads to zero. The cache retains four sources accounting for 7,293,043 units instead of one source accounting for 1,586,304. For eight sources, loads fall from 160 to 80; the fixed budget retains four sources accounting for 6,603,741 units. The larger-than-budget case therefore still performs some uncached work, as intended.

Isolated index construction allocates 45.55 to 10.58 MB for the first German source, and 34.44 to 2.27 MB for the first English source. This reduction also benefits cache misses and first indexing rather than relying entirely on extra retention. First fresh-engine observations are not uniformly faster: the expanded eight-source first query was 642 ms after versus 482 ms before in one observation, despite lower allocations. No cold-start speedup is claimed on that evidence.

## Android ART comparison

Both implementations ran consecutively on the owned headless Pixel_8a emulator (Android 14 / API 34, x86-64), with eight repeated queries per group and the exact bundled set. All 28 key/result fingerprints agree.

| Repeated workload | Before median | After median | Before allocated/query | After allocated/query |
| --- | ---: | ---: | ---: | ---: |
| Four bundled sources | 1,511.87 ms | 8.38 ms | 181.62 MB | 0.131 MB |
| Four bundled sources, text already parsed | 1,172.01 ms | 7.31 ms | 130.20 MB | 0.131 MB |

Eight repeated bundled queries went from 32 source loads to zero. Retention changed from one source / 1,586,304 units to four / 7,293,043, matching the desktop cache behavior. Isolated first-source index allocation fell from 40.21 to 10.70 MB.

Absolute ART ratios are particularly unstable: the unchanged verified-read stage measured 65.18 versus 11.19 ms and parsing 71.22 versus 15.58 ms. Boot/background activity, compilation state and shared-host load are uncontrolled. The large repeat-time ratio is therefore not a portable speedup claim; removed reloads and allocation traffic corroborate the implementation change. Some tiny allocation deltas read as zero, which is not proof of allocation-free execution. These are shell component measurements without a release APK, R8 or full UI, and no physical-phone or battery result is claimed.

## Validation

Two focused synthetic cache regressions cover cyclic eviction when a scan exceeds the budget and oversized sources displacing warm entries. They protect bounded state/admission behavior that caused the measured problem (benefit assessed above 6/10). They are compiled with the existing Unicode/range/cache regressions; ordinary test-suite execution stays paused under the owner's standing instruction. The before/after fingerprint comparisons are part of the authorized profiling workflow.

The bounded application compile passed on 2026-10-26 in 3m 54s (36 tasks, 15 executed), covering `:androidApp:compileDebugKotlin`, `:desktopApp:compileKotlin` and `:shared:compileTestKotlinJvm`. Existing unrelated deprecation and test-configuration warnings remain. No APK, UI suite or iOS build was run. The helper waited for another session's preview to release the shared build lock; no other process was interrupted or lock bypassed.

The [durable numeric evidence](translation_Search_Optimization_2026-10-26.json) preserves all four complete run summaries, comparisons and compiler/source/input fingerprints. Disposable logs and binaries remain in the four `Scratch/Profiling/Translation_{Before,After}_{Bundled,Eight}` folders. The owned emulator's dedicated profiling folder was cleaned and the emulator stopped after both runs. Arabic search, folding and highlighting retain their original archived source hashes.

Final input verification passed for both six-file bundled runs and both ten-file expanded runs, checking originals, copies and compiled-source hashes. Local documentation targets passed for seven changed pages and 54 links. The original report's unrelated unregistered-image findings remain outside this change; no global asset-verifier pass is claimed.

## Profiling workflow

The standalone profiler compiles selected production functions with the same harness; it does not install or launch the app. The commands below run from the repository root on javPc.


From the repository root on javPc, with the emulator stopped during compilation:

```sh
uv run Code/Development/Search_Profiling/run.py prepare
uv run Code/Development/Search_Profiling/run.py jvm --samples 20
uv run Code/Development/Search_Profiling/run.py jvm --samples 12 --jfr
uv run Code/Development/Search_Profiling/run.py dex
uv run .agents/skills/app-skills/Code/Device/emulator.py start
# Set SERIAL and SESSION from the start output.
uv run Code/Development/Search_Profiling/run.py android --device "$SERIAL" --samples 8
uv run Code/Development/Search_Profiling/run.py cleanup --device "$SERIAL"
uv run .agents/skills/app-skills/Code/Device/emulator.py stop --session "$SESSION"
uv run Code/Development/Search_Profiling/run.py verify
uv run Code/Development/Search_Profiling/summarize.py Scratch/Profiling/Search
```

`prepare` checks ten original files against the manifest, copies their unchanged bytes into ignored Scratch and compiles the source subset. Cached compiler/dependency jars are required; nothing is downloaded. Every execution checks source fingerprints and corpus-copy hashes. `verify` checks the original input hashes again. All reports contain only timings, allocations, source IDs, references and counts; query strings, text and exceptions containing text are never logged.

The Android command requires an explicit emulator serial and runs a standalone `app_process` workload. It writes only its dedicated `/data/local/tmp/tatmain-search-profile` folder. It does not access the installed app's private data, preferences or downloads. Emulator lifecycle belongs to the existing app-skills helper. Results default to `Scratch/Profiling/Search`; use `--output` for another run so earlier evidence is retained.

For the exact current bundle, prepare with `--bundled --output Scratch/Profiling/Search_Bundled`, then use that `--output` on every subsequent command. This reads the existing generated translation index without rebuilding the app and refuses a changed bundle shape. The inspected bundle contains `de.aburida`, `en.sahih`, `en.transliteration` and `ur.jalandhry`. Its first-source stage therefore measures German rather than English; labels ending in `.one` describe the first source in that run, not a hard-coded language.

## What is measured

- Translation verified local read, production parsing, index creation and indexed scans.
- One-, three- and eight-source searches with each implementation's production retention budget (2,000,000 before, 8,000,000 after); loader counts expose cache reuse or eviction.
- Eight-source searches with already parsed translations, separating file/parser cost from repeated index construction.
- Both Arabic highlight paths across all 6,236 references, largest alignment matrices, and the first 50 hits for three frequent queries derived from imported keys.
- Separate desktop JFR allocation and CPU samples. Instrumented timings are excluded from the primary timing table.

The desktop run uses HotSpot with a 512 MiB maximum heap. Android uses the emulator's ART shell process, without R8 or a release APK's compilation profile. Allocation counters are cumulative bytes allocated during a sample, not retained heap or peak RSS. The loader reads ordinary local files rather than Compose resources and uses Java SHA-256 for verification; production parsing, indexing and matching stay unchanged. OS file caches are warm, source selection is fixed, query cases are exploratory, and the harness does not measure rendering, the search field's 150 ms pause, or phone performance.

## Compare an implementation change

Prepare a baseline with `--baseline --bundled --output Scratch/Profiling/Translation_Before_Bundled` and the current implementation with `--bundled --output Scratch/Profiling/Translation_After_Bundled`. The baseline helper uses a pinned Git revision and refuses any source byte that differs from the original report's SHA-256 evidence; it never changes the checkout. Profile both with the same sample count, then run:

```sh
uv run Code/Development/Search_Profiling/compare.py Scratch/Profiling/Translation_Before_Bundled Scratch/Profiling/Translation_After_Bundled
uv run Code/Development/Search_Profiling/compare.py Scratch/Profiling/Translation_Before_Bundled Scratch/Profiling/Translation_After_Bundled --runtime android
```

`compare.py` refuses missing or unequal source-key/result/range fingerprints. The profiling harness additionally reports retained-source counts and accounted characters by inspecting its private cache; this adds no diagnostics API to the app. To profile the expanded set without recompiling, use `prepare --reuse-from` with the corresponding output, omit `--bundled`, and keep `--baseline` for baseline reuse. Source fingerprints and every input copy are still checked. Do not compile or run another timed workload concurrently with a profiling run.

After completing comparisons, `summarize.py` accepts multiple run folders and `--archive PATH` to preserve all numeric results, comparisons and source/input fingerprints in one durable JSON file. Raw inputs and query text are never archived.
