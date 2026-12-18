# Milli limitations and possible remedies

Investigated 2026-10-27 after the compressed Caddy delivery proof (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/compressed_Pack_Proof.md`). Delivery works on the tested Android host; matching still differs from Kotlin. This page separates source-supported options from implemented remedies. Production search and Arabic highlighting remain unchanged.

The reference is the existing clean Meilisearch clone, pinned at `731937cf5231e3e9ebbb858b94f65f9469b0f494`, workspace 1.55.0. The existing Installations/Refac_Docs notes concern a server for documentation search, not an Android library benchmark. This investigation used that source and those notes. A separate official-documentation clone was not found in the inspected reference registries/folders; do not claim one was read.

## Settings and the matching boundary

The [query parser](https://github.com/meilisearch/meilisearch/blob/731937cf5231e3e9ebbb858b94f65f9469b0f494/crates/milli/src/search/new/query_term/parse_query.rs) marks the last unquoted word as a prefix candidate, subject to settings. Earlier words are ordinary token matches. Its [derivation code](https://github.com/meilisearch/meilisearch/blob/731937cf5231e3e9ebbb858b94f65f9469b0f494/crates/milli/src/search/new/query_term/compute_derivations.rs) resolves prefixes through prefix iteration and typos through automata. Changing result order cannot recover an inside-word candidate never retrieved.

Strict mode already disables typo tolerance, requires all terms, removes a total-hit cap, asks for exhaustive counts and applies canonical ID ordering. Repeating these settings is not a new fix. Removing the `typo` ranking criterion alone does not disable typo expansion. Internal `make_ngram` joins adjacent query words for word-boundary mistakes; it is not a character-trigram index for arbitrary infix search.

The [original comparison](milli_Prototype.md) owns failures and timings: strict matches 10/26 complete bundled fingerprints and ranked 1/26, including empty results. Optional typo/ranked behavior can have its own contract; exact replacement still needs equivalent counts, IDs, order and ranges.

## An existing `CONTAINS` path

The pinned [facet evaluator](https://github.com/meilisearch/meilisearch/blob/731937cf5231e3e9ebbb858b94f65f9469b0f494/crates/milli/src/search/facet/filter/index_filter.rs) implements `Condition::Contains`: a `memchr::memmem::Finder` scans the selected field's level-zero facet strings and unions matching document bitmaps. This is a candidate route before maintaining an infix fork. It scans facet values rather than supplying an accelerated full-text infix index. The server exposes an experimental contains-filter option; embedding the internal implementation still requires pinning and proof.

The key needs a filterable field and a new index build. Combining the filter with the existing full-text query can still discard inside-word hits. The filter also does not supply our exact highlight spans or canonical result order. `normalize_facet` applies compatibility decomposition, trimming and lowercase, so equivalence with our already-derived keys must be checked.

There is also a concrete length boundary: `MAX_LMDB_KEY_LENGTH` is 500 and `MAX_FACET_VALUE_LENGTH` is **468 bytes** at this pin. The [facet extractor](https://github.com/meilisearch/meilisearch/blob/731937cf5231e3e9ebbb858b94f65f9469b0f494/crates/milli/src/update/new/extract/faceted/extract_facets.rs) truncates at a valid UTF-8 boundary. Storing a whole long key as one facet cannot be assumed to preserve tail matches.

A bounded read-only audit of the verified derived corpora found:

| Corpus | Records | Derived keys longer than 468 bytes | Maximum key bytes |
| --- | ---: | ---: | ---: |
| Four sources | 24,944 | 692 | 2,305 |
| Eight sources | 49,888 | 1,473 | 2,305 |

These lengths are **before facet normalization**, not observed filter omissions. No `CONTAINS` index/query ran. None of the current mechanically targeted queries needs a match beyond its target's first 468 bytes, so the old cases alone could miss the new boundary problem.

Reproduce with `uv run Code/Development/Milli_Prototype/Analysis/limits.py`. It checks the clone pin and original/derived identities, reads the bound from source and writes only structural counts/digests. `--corpus PATH` selects an existing verified comparison; `--report PATH` stores evidence. The [numeric audit](milli_Limits_2026-10-27.json) owns hashes and scope. A filter proof needs mechanically selected tail matches, long multi-byte keys, normalization and query-operator cases, inshallah.

## Remedies to compare

| Approach | Benefit | Costs / proof required |
| --- | --- | --- |
| Explicit optional ranked milli | Retains demonstrated word/prefix/typo behavior. | Domain relevance and mobile resources. It does not restore substring equivalence. |
| Filterable bounded chunks + `CONTAINS`, then exact native acceptance | Can preserve long-key candidates without changing upstream query derivations. | Overlap derived from permitted query-term byte length; normalization/truncation coverage; complete candidate counting/paging; extra facet size and scan cost. |
| Character-gram candidate field/index + exact native acceptance | Inverted candidates can retrieve interior matches without scanning every full key. | Extra disk/import/RAM, Unicode-safe grams, explicit short-term algorithms and complete multiword coverage. Existing word-join ngrams are different. |
| Independent persistent Rust substring matcher | Compares the same matching contract with Kotlin. | Exact spans/count/order, cancellation, identity, storage and device benchmarks. Milli results do not establish this alternative. |
| Milli infix fork | Changes the actual derivation/search graph. | Upstream/internal-API maintenance, candidate caps, ranking and highlight proof. Consider after supported candidate alternatives are measured. |

Exact acceptance can run in the Rust adapter and return IDs/ranges to the existing original-text projection. It is an explicit algorithm stage, not a silent switch to Kotlin after native failure. Post-filtering only the first 50 ranked hits loses valid later candidates and corrupts totals/pagination. `Search::candidates` narrows the search universe; it cannot widen full-text matching. Indexing every possible substring risks quadratic growth; reversing keys supplies suffix lookup, not arbitrary interior lookup.

## Native size and resource work

The pinned [milli manifest](https://github.com/meilisearch/meilisearch/blob/731937cf5231e3e9ebbb858b94f65f9469b0f494/crates/milli/Cargo.toml) declares Candle, transformer/tokenizer and related dependencies unconditionally. `default-features = false` does not make them optional. A lexical-only feature split is a plausible upstream/fork improvement, but compile dependencies alone do not quantify linked bytes. Inspect linked sections before promising savings.

The delivery wrapper's inspected ELF NEEDED entries are `libdl.so`, `libm.so` and `libc.so`, without an explicit `libc++_shared.so` dependency. The proof still supplies/loads the C++ runtime. Removing it deserves a fresh installed-host load/import/search check; NEEDED alone does not rule out runtime-resolved dependencies. No runtime was removed here.

Compression reduces transfer bytes, not index import, decoded storage or native heap/mapped pages. The linked delivery/comparison pages own those numbers. A persistent Kotlin/SQLite comparison remains relevant, particularly because the eight-source Kotlin workload exceeds its cache budget. These findings do not justify a UI-framework or main-language migration.

Next engine experiment: bounded derived chunks with `CONTAINS`, complete native exact acceptance and the added boundary cases, against optimized Kotlin fingerprints. Keep its index and report separate from the measured baseline. Adoption needs matching, latency, memory, import and storage evidence together, inshallah.
