# Search requirements and evaluation

Checked 2026-10-25. This is the research stage requested for [N5](../../Decisions/translation_Search.md). N5 needs forgiving lookup across installed translations, including Urdu, while retaining source attribution and the current screen. Conceptual retrieval is a possible extension, not a reason to replace reliable literal lookup.

## Retrieval contract

- The [Quran text boundary](../../Decisions/quran_Text_Boundary.md) applies. Display and copying resolve a stable source ID to the exact imported text. A derived search representation never becomes the displayed source. A missing, incompatible or corrupt index causes a descriptive error.
- No fact extraction, generated summaries, inferred beliefs, rewritten translations or generated religious answers. Relevance scores express similarity, not religious correctness. This study contains no Quran text or published translations.
- Scope by installed source and language; report the translator/source on every app result. A query in Arabic script must not automatically exclude Urdu translation search. Cross-language retrieval needs its own evidence.
- Literal lookup remains useful offline. Semantic retrieval needs calibrated relevance handling so an unrelated query does not present the nearest unrelated passage as an answer. A future product policy needs owner review and domain relevance labels.
- Index/model identity includes source checksum, embedding model revision, tokenizer, pooling, prefixes, dimension and encoding. Document and query vectors from incompatible models must never be mixed.

## Local study

The owner explicitly requested these engine tests. Benefit: 9/10, because they decide whether to introduce a server, native runtime and large model downloads. The app's paused automated test suite stays paused; these are separate investigation scripts.

`Code/Development/Search_Investigation/fixtures.json` owns 24 short synthetic help documents in English, German, Urdu and Arabic and 25 labelled queries. There are 23 positive queries: three literal, two accent, two typo, eight paraphrase, two negation, four multilingual and two cross-language; two unrelated queries have no relevant result. Arabic here is ordinary app-help prose, never scripture. The two cross-language queries exclude English documents. This small authored set is a smoke evaluation, not a representative benchmark or a claim about Quran search quality.

One label correction was made after the initial smoke run: `bookmarks` accepts both saving and retaining bookmarks. Every engine in the final evidence uses that same corrected fixture hash. No engine parameter or threshold was tuned to these labels. The Meilisearch hybrid ratio is the documented starting value, 0.5.

Report hit@1 and hit@3: whether any labelled relevant source occurs in the first one/three hits. MRR@3 is the reciprocal rank of the first relevant hit, averaged across positive queries. These are not recall over every relevant passage. Also report both unrelated queries separately and verify that every returned source text equals the fixture exactly. Do not compare numeric relevance scores between engines.

CPU-only, sequential runs on javPc. Timings are per-query wall time in one small warmed batch, with cold outliers retained. They are neither a p95 load test nor mobile battery/thermal measurements. Exact vector scans and vector indexes use the same real E5 embeddings. OpenViking's small vector-layer test post-filters the complete result set before selecting three hits; its HTTP test similarly filters a complete set. Meilisearch/Hindsight apply language filters in their APIs.

The direct E5 trial includes tokenization, query encoding and a vector scan. The OpenViking vector-layer and Meilisearch supplied-vector trials exclude query encoding; their numbers must not be compared as full-query latency. OpenViking HTTP includes the real local encoder, ingestion and source reads. Peak RSS of an HTTP client is not server memory: process trees and server snapshots are recorded separately. Summed RSS can double-count shared pages and is not PSS.

## What remains unproved

No phone, iOS build, battery use, thermal throttling, concurrent production traffic or large real translation corpus was tested. Model language coverage is not language quality. No corpus rights were changed, no source files were rewritten, and no claim about religious interpretation follows from this fixture. A product semantic feature needs source-approved derived indexes and a domain evaluation with exact citations, misleading near-matches and unfamiliar languages.
