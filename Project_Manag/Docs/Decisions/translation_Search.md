# Native translation search

The owner chose native forgiving search for N5 on 2026-10-25, after the [CPU-only engine investigation](../Investigation/Search/linker_Search.md). It searches verified installed translations offline, independently of which translation the reader shows. The current screen, typography, colors and controls stay in place. This decision adds no engine service, embedding model, dependency or asset download.

## Matching and source text

`core/search/translation` owns the matching engine; `feature/surahlist/search` owns the existing result rows. The view model supplies installed source IDs and loads their verified files. Arabic search keeps its existing index and Madani display; an Arabic-script query also searches translations so an Urdu keyboard is not excluded.

- A disposable key uses compatibility decomposition (NFKD), lowercasing, selected accent/vowel-mark removal, punctuation/whitespace boundaries and apostrophe joining. Every distinct query word must occur within the same ayah, in any order, including inside a longer word. German sharp s and Greek final sigma have matching equivalents. Arabic/Persian keyboard forms of yeh, kaf and heh match; Urdu bari yeh and do-chashmi heh remain distinct. Essential vowel signs in scripts such as Devanagari stay significant. This is lexical matching, without edit-distance, meaning or cross-language matching.
- Imported passages are never overwritten. Search and result rows use the existing `Translation.plain` representation that copying already uses; the existing markup parser remains unchanged. No published wording is generated or rewritten.
- Only retained hits receive an offset projection. Each key character maps to a whole original scalar/combining cluster, so decomposed accents, expanded letters and surrogate pairs cannot split a highlight. The projection must equal the indexed key; disagreement raises a descriptive error containing the source ID and reference, never the source text.
- Each row names its source language, title and translator. Results sort by surah and ayah, then source ID, with at most 50 rows across all sources. The total counts source/ayah matches, so two translations of one ayah count twice. Tapping a row selects that source before opening the reader; Back retains the query. Enter opens the first available place, Arabic hit or translation hit in that order.

Android and desktop use Java's [Normalizer](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/text/Normalizer.html). The iOS adapter uses Foundation's [compatibility decomposition](https://developer.apple.com/documentation/foundation/nsstring/decomposedstringwithcompatibilitymapping); its category property has an explicit import, following Kotlin's [Objective-C category mapping](https://kotlinlang.org/docs/native-objc-interop.html#extensions-and-category-members). iOS compilation remains unverified on this Linux host.

## Work and memory bounds

The existing field searches after a 150 ms pause, at three folded characters with a letter, or two Arabic-script letters. New text or a changed installed-source set cancels the old request and resets its results immediately. A loading line stays visible until the current request returns. Download changes publish the source set before awaiting cache invalidation, allowing the running query to release its lock.

Indexing and scanning run on `Dispatchers.Default`, check cancellation every 32 rows and load sources sequentially. The search cache is separate from the reader's loaded translations. Since the [2026-10-26 measured fix](../Research/translation_Search_Optimization.md), it retains at most 8,000,000 UTF-16 code units across imported strings, a separate plain representation when markup exists, and derived keys. This fits the four bundled sources (7,293,043 units). It caps accounted UTF-16 payload at 16 MB, not total RAM: object overhead, the currently searched source, bounded hits and the reader's own cache are additional.

A scan protects already cached requested sources, so a catalogue larger than the budget reuses a warm subset instead of evicting every entry before its next use. Admission can evict unprotected entries; an oversized source still participates without being retained. Removed sources leave both caches and decrement retention accounting. An unknown source, wrong returned source ID or invalid request raises a hard error. The original 2,000,000-unit budget and its cyclic eviction are preserved in the baseline profile, not the current implementation.

## Still owed

Phone latency, rapid-query and source-removal behavior, translator selection, large text and right-to-left presentation still need the [owner's phone check](../../Live_Working/Owner_Checks/on_The_Phone.md). The Foundation adapter and the native regressions need a Mac build, tracked in [Open issues](../../Live_Working/open_Issues.md#deferred). Automated test execution is paused under the owner's standing instruction, so the regression sources are compiled but not run.

The [component profile](../Research/search_Profiling.md) (cache and index churn, allocation and CPU) and the [cache and allocation fix](../Research/translation_Search_Optimization.md) are research; neither replaces the phone checks.
