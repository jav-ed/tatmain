# Native translation search

The owner chose native forgiving search for N5 on 2026-10-25, after the [CPU-only engine investigation](../Investigation/Search/linker_Search.md). It searches verified installed translations offline, independently of which translation the reader shows. The current screen, typography, colors and controls stay in place. This decision adds no engine service, embedding model, dependency or asset download.

## Direct semantic search is shelved

**Owner decision, 2026-12-13.** Keep offline word and reference lookup. Pause work on direct semantic search, including further model tuning and mobile integration. The tested methods too often missed relevant ayat when readers described a subject in their own words. Matching the same reference across translations was a different task.

**Query expansion, 2026-12-14.** Keep QMD 0.6B and Gemma 3 270M IT out of the app. Adding their suggested terms to the strongest conversational search lost more top-three matches than it gained. Both models also added delay and memory use on the phone. The [Android experiment](../Investigation/Search/query_Expansion.md) points to the results in Installations.

Reconsider this if a substantially different retrieval method or better training data becomes available. Judge it on fresh searches from independent readers, including difficult near matches and searches with no suitable result. The [search investigation](../Investigation/Search/linker_Search.md) points to the evidence. Browsing reviewed topics and finding similar ayat remain separate [later features](../Descr/Features/Open/study_And_Duas.md).

## Matching and source text

`core/search/translation` owns the matching engine; `feature/surahlist/search` owns the existing result rows. The view model supplies installed source IDs and loads their verified files. Arabic search keeps its existing index and Madani display; an Arabic-script query also searches translations so an Urdu keyboard is not excluded.

- A disposable key uses compatibility decomposition (NFKD), lowercasing, selected accent/vowel-mark removal, punctuation/whitespace boundaries and apostrophe joining. Every distinct query word must occur within the same ayah, in any order, including inside a longer word. German sharp s and Greek final sigma have matching equivalents. Arabic/Persian keyboard forms of yeh, kaf and heh match; Urdu bari yeh and do-chashmi heh remain distinct. Essential vowel signs in scripts such as Devanagari stay significant. This is lexical matching, without edit-distance, meaning or cross-language matching.
- Imported passages are never overwritten. Search and result rows use the existing `Translation.plain` representation that copying already uses; the existing markup parser remains unchanged. No published wording is generated or rewritten.
- Only retained hits receive an offset projection. Each key character maps to a whole original scalar/combining cluster, so decomposed accents, expanded letters and surrogate pairs cannot split a highlight. The projection must equal the indexed key; disagreement raises a descriptive error containing the source ID and reference, never the source text.
- Each row names its source language, title and translator. Results sort by surah and ayah, then source ID, with at most 50 rows across all sources. The total counts source/ayah matches, so two translations of one ayah count twice. A tap opens the reader at that ayah ([what it shows](#what-a-tap-opens)); Back retains the query. Enter opens the first available place, Arabic hit or translation hit in that order.

Android and desktop use Java's [Normalizer](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/text/Normalizer.html). The iOS adapter uses Foundation's [compatibility decomposition](https://developer.apple.com/documentation/foundation/nsstring/decomposedstringwithcompatibilitymapping); its category property has an explicit import, following Kotlin's [Objective-C category mapping](https://kotlinlang.org/docs/native-objc-interop.html#extensions-and-category-members). iOS compilation remains unverified on this Linux host.

## Words in the explanations

Owner, 2026-12-23: the search also looks into what the translators explain (the texts of QuranEnc have such explanations), so an ayah can be found by a word that stands only there. The idea is from IslamHouse's advice for search (Quran_Resources, `Project_Manag/Docs/External/Providers/Collections/islamic_Content_Association.md`).

- **Kept apart.** These ayat stand after every match in a translation, under "Found in the explanations of the translators", each with "Explanation" and its number. They are counted and limited on their own, so they never push out a match in a translation and are never taken for the words of the ayah.
- **One explanation must hold all the words.** Words spread over the ayah and its explanation are no match, because nothing on the row could show why it was found. An ayah that its own words already found is not listed again.
- **A long explanation is seen through a window** of five lines around the word that was found (`MatchWindow.kt`), because one of a page's length pushed every other result away. The text behind it is whole; it is never cut or given dots.
- **A tap** opens the ayah with exactly that explanation open ([below](#what-a-tap-opens)).

It is still a search for words. Search by meaning stays shelved.

## What a tap opens

Owner, 2026-12-23: **a search never changes what the reader chose to read.** The reader opens with their own translation, and only at the found ayah the translation it was found in stands under it, with its name and, for a match in an explanation, that explanation open. With Arabic alone, or no translation chosen, the found one stands at that ayah too. It is gone the next time the reader is opened from somewhere else.

Dropped: choosing the found translation for good, as it was since 2026-10-25 (one tap on a result silently replaced the translation somebody had chosen), and showing the found translation for the whole surah (the reader looks changed, and nothing says why).

In the code: `FoundText` travels with the route, `feature/reader/ayah/translation/FoundTranslation.kt` loads and shows it.

## Work and memory bounds

The existing field searches after a 150 ms pause, at three folded characters with a letter, or two Arabic-script letters. New text or a changed installed-source set cancels the old request and resets its results immediately. A loading line stays visible until the current request returns. Download changes publish the source set before awaiting cache invalidation, allowing the running query to release its lock.

Indexing and scanning run on `Dispatchers.Default`, check cancellation every 32 rows and load sources sequentially. The search cache is separate from the reader's loaded translations. Since the [2026-10-26 measured fix](../Research/translation_Search_Optimization.md), it retains a bounded number of UTF-16 code units across imported strings, a separate plain representation when markup exists, and derived keys. The limit is 11,000,000 since 2026-12-23, so that all five bundled sources fit (about 10,250,000 with the Rowwad text and its explanations); with 8,000,000 every search would have loaded one of them again. **A new bundled source means checking this limit.** It caps accounted UTF-16 payload at 22 MB, not total RAM: object overhead, the currently searched source, bounded hits and the reader's own cache are additional.

A scan protects already cached requested sources, so a catalogue larger than the budget reuses a warm subset instead of evicting every entry before its next use. Admission can evict unprotected entries; an oversized source still participates without being retained. Removed sources leave both caches and decrement retention accounting. An unknown source, wrong returned source ID or invalid request raises a hard error. The original 2,000,000-unit budget and its cyclic eviction are preserved in the baseline profile, not the current implementation.

## Still owed

Phone latency, rapid-query and source-removal behavior, translator selection, large text and right-to-left presentation still need the [owner's phone check](../../Live_Working/Owner_Checks/on_The_Phone.md). The Foundation adapter and the native regressions need an iOS run (iPhone or simulator), tracked in [Open issues](../../Live_Working/open_Issues.md#deferred). Automated test execution is paused under the owner's standing instruction, so the regression sources are compiled but not run.

The [component profile](../Research/search_Profiling.md) (cache and index churn, allocation and CPU) and the [cache and allocation fix](../Research/translation_Search_Optimization.md) are research; neither replaces the phone checks.
