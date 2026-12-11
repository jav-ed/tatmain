# Search engines and deployment

Assessment dated 2026-10-25, based on [local measurements](local_Results.md) and pinned upstream sources. **Recommendation: finish N5 with native forgiving lexical search across installed translations. Keep semantic retrieval as a separate measured capability.** For a server experiment, Meilisearch with multilingual embeddings is the strongest fit among the tested server options. For offline semantics, investigate a smaller/quantized multilingual encoder with a source-ID vector pack before adopting any runtime. No app dependency, interface or production service was changed by this investigation.

## What each component contributes

An embedding model maps text to a vector. An index finds nearby vectors or keyword matches. Agent memory adds retained experiences, relationships, updates and often generated summaries. An LLM generates text or plans actions. Semantic retrieval needs the first two; the local tests needed neither a chat model nor a GPU.

| Candidate | What it provides | Tatmain assessment |
| --- | --- | --- |
| Native lexical index / SQLite FTS | Deterministic word search, filters and offline storage. Accent handling depends on the tokenizer/derived representation. | **Use this class of approach for N5.** Keep original offsets/text separate. The existing in-memory path may be enough; do not add SQLite solely because it appears in this comparison. FTS availability needs verification in the chosen Android/iOS SQLite distribution. |
| Direct multilingual E5 embeddings | Cross-language similarity without an LLM. Local CPU inference succeeded. | **Best semantic baseline tested.** Current float32 model/tokenizer and memory are too large to adopt casually for mobile. Quantization and phone evidence remain open. |
| Meilisearch | Dedicated HTTP lexical/typo search and hybrid vector search. Accepts supplied document/query vectors, so a paid embedding provider is unnecessary. | **Preferred server option for a later semantic experiment.** It handled both typos and accepts the same E5 vectors. Requires a running search service, plus a query encoder somewhere. |
| Hindsight | Agent memory on a Python API and PostgreSQL, with semantic/BM25/graph/temporal retrieval and optional extraction/reflection. | **Keep for curated development memory; do not adopt for the reader's N5 search.** Ludo's LLM-free chunks profile works, but the extra memory machinery adds cost and that profile underperformed the direct encoder. This is a workload/configuration verdict, not a general rejection of Hindsight. |
| OpenViking | Filesystem-style resources/memory/skills, vector storage and optional semantic summaries/planned retrieval. | **Useful for an agent knowledge workspace; shelve for N5.** `vectors_only` plus `find` genuinely works without a VLM, but matched the direct E5 quality with more services/configuration. Generated L0/L1 summaries and evolving memory are unnecessary for a fixed source corpus. |
| Needle 3 | Compact native model/runtime with embeddings, tool calling and extraction. | **Keep as a mobile experiment, not the chosen multilingual search model.** The full-depth embedding trial ran, but missed more queries, lost both cross-language cases and emitted vectors eight times wider than E5. Tool-call benchmarks do not establish translation-search quality. |

The lexical and semantic profiles have different strengths. Meilisearch's lexical mode was better on the two typos than pure E5. All tested semantic profiles returned unrelated nearest neighbours on the two absent questions. A hybrid engine alone does not solve relevance calibration, source identity or religious correctness.

## Where it can run

| Arrangement | Device does | Server does | Offline behavior and costs |
| --- | --- | --- | --- |
| Native lexical search | Matches an installed text/index pack | Optionally delivers versioned packs | Search works after download; no embedding model or query upload. Lowest operational complexity. |
| Native semantic/hybrid search | Encodes each query and searches installed document vectors, optionally with a lexical index | Can precompute document vectors and serve immutable packs/models | Offline after download. Needs a real mobile encoder runtime, tokenizer, compatible weights and memory/storage budget. Document vectors alone cannot encode a new query. |
| Server semantic/hybrid API | Sends a query and renders source-resolved results | Encodes queries and runs Meilisearch or another index | Needs connectivity. Server sees queries; latency, availability and capacity become product dependencies. CPU hosting works locally; g12 capacity has not been measured for this workload. |
| Mixed execution | Could encode locally and send only vectors, or keep lexical local and request semantic results explicitly | Hosts a remote vector index or optional online feature | More version coordination. A query vector is not a privacy guarantee. Do not silently substitute engines when one fails. |

**Native feasibility:** [ONNX Runtime Mobile](https://onnxruntime.ai/docs/tutorials/mobile/) supports Android and iOS, so a Kotlin app can use platform-specific encoder adapters. This is runtime support, not proof that this exact E5 model is efficient on a phone. Needle's pinned artifact repository lists Android/iOS static libraries and its C API; Android needs a JNI/NDK bridge, while iOS needs a native interop bridge. Neither integration was built here. The Python SDK is not the library to bundle into a KMP app.

Hindsight's tested Python/PostgreSQL stack and OpenViking's Python server stack are server/desktop candidates here. Meilisearch's measured binary is a Linux HTTP server. No supported, ready-to-bundle Android/iOS server package for these three was established by this review. Porting their internals is a separate engineering project; a client SDK calling a server does not make the server run natively on a phone.

### Offline Meilisearch review, 2026-10-26

The owner clarified that search must work offline; online could be optional later. The translation cache/allocation bug is handled first in [the Kotlin fix](../../Research/translation_Search_Optimization.md).

The current [SDK page](https://www.meilisearch.com/docs/resources/help/sdks) describes clients, and the [self-hosted quick start](https://www.meilisearch.com/docs/resources/self_hosting/getting_started/quick_start) starts an HTTP service. Those paths do not establish an engine embedded into the Android/iOS app.

There is a more relevant offline route in the repository: [milli's README](https://github.com/meilisearch/meilisearch/blob/main/crates/milli/README.md) identifies an internal Rust engine library managing one index. Its [Cargo manifest](https://github.com/meilisearch/meilisearch/blob/main/crates/milli/Cargo.toml) sets `publish = false` and depends on multiple sibling workspace crates, LMDB/heed, tokenizers and Candle components. These are source observations, not measured mobile binary or RAM costs.

The owner confirmed Rust, rather than an HTTP REST API. Existing clones were inspected instead of duplicated (they moved to `Installations` on 2026-11-18, see the end of this paragraph): `Refac_Docs/Repos/meilisearch` was at `731937cf5231e3e9ebbb858b94f65f9469b0f494` (workspace 1.55.0), and the Meilisearch documentation clone is beside it. Installations' `Project_Manag/Docs/Investigation/Search/Meilisearch/linker_Meilisearch.md` identifies that ownership and clone location; resolve both first-party checkouts through [Internal repo paths](../../Setup/internal_Repo_Paths.md). The pinned milli manifest confirms the internal-library route, its unconditional Candle/tokenizer dependencies, and an LMDB POSIX-semaphore feature. Those dependencies cannot be assumed to disappear just by avoiding HTTP. No Android/iOS build or ABI size was established. `Quran_Code/Repos/openviking` and `Repos/needle`, and Ludo's Hindsight source/workflow, were the references for the other candidates; no new clone was needed. On 2026-11-18 all of these clones were removed from their repositories and replaced by shared clones in `Installations` (`Repos/Search/`, latest state); the pinned Meilisearch commit for the milli prototype is recreated on demand, see [Reference repos](../../Setup/repos_List.md).

Using Rust changes the binding/build options, but does not turn the tested Python/PostgreSQL Hindsight or Python OpenViking stacks into embedded mobile libraries. Needle already exposes a native C API, so Kotlin can call it through platform adapters without rewriting the app in Rust. A Rust wrapper would not repair its measured multilingual retrieval misses. For Meilisearch, a pinned milli library could avoid the HTTP server; this is the candidate whose integration shape actually changes. Its new ranking, tokenization and UTF-8 offsets would still need an explicit comparison with the app's current matching and UTF-16 highlight contract. A Rust port of the existing compact index is a separate, smaller performance experiment, not equivalent to adopting Meilisearch's capabilities.

**Assessment:** an offline port is conceivable; the reviewed official sources do not provide a supported Android/iOS embedded package. Adopting milli means owning a pinned source build, native bindings and platform/storage lifecycle, then proving both mobile targets and source-preserving match/range behavior. A Rust client SDK alone supplies none of this. No port, engine dependency, network search route or downloaded model was added. Given the measured Kotlin improvement, do not replace the current offline path merely to remove its original caching bug. Reconsider an isolated engine prototype when desired typo/ranking/semantic capabilities justify that work; compare it against the optimized baseline, not the original cache-thrashing implementation.

**Subsequent evidence, 2026-10-27:** the owner authorised the [isolated milli prototype](milli_Prototype.md). It now has real offline Linux/Android JNI results against optimized Kotlin, plus measured matching differences, artifact/storage and import costs. That report supersedes the build-unknown status of the dated review above. The app still uses Kotlin search; packaged Android and iOS adoption remain unproven.

## What Caddy supplies

The owner's two ideas are both possible:

1. **Static delivery:** Caddy's [file server](https://caddyserver.com/docs/caddyfile/directives/file_server) serves immutable index/model packs. The phone downloads and verifies them, then runs its own search engine. Our local test verified full SHA256 equality, range retrieval and retained data after Caddy stopped. A production pack needs source/model revisions, source hashes, language/source IDs, vector dimension, tokenizer/pooling/prefix identity and exact displayed-source mapping. Rehosting Quran assets is not implied; existing source/license/download rules still apply.
2. **Search API:** Caddy's [reverse proxy](https://caddyserver.com/docs/caddyfile/directives/reverse_proxy) forwards requests to a running engine/encoder. Caddy handles delivery/proxying; the search process still needs RAM and CPU. Installations already owns the Meilisearch/Caddy deployment investigation. This task did not change or contact its live service.

For a future native semantic pack, the intended flow is:

```mermaid
flowchart LR
    C[Caddy: versioned model and index pack] --> D[Verified device cache]
    Q[Reader query] --> E[Native query encoder]
    D --> E
    E --> V[Local vector and lexical lookup]
    D --> V
    V --> S[Source IDs resolved to exact imported text]
```

An ANN engine is not automatically necessary for a few thousand records; a compact exact dot-product matrix is a reasonable baseline to benchmark. Float32 vector storage is `records × dimension × 4` bytes before index overhead. Neither phone latency nor the point at which ANN becomes worthwhile was measured here.

## Source and licence checks

These identify upstream declarations, not legal advice or a final distribution approval. Model/data rights are separate from engine code rights.

- [Hindsight](https://github.com/vectorize-io/hindsight) declares MIT. Its upstream defaults describe fact extraction/reflection; `.agents/skills/hindsight-memory/SKILL.md` of `Unfair_Code` (called `Ludo_Game` when this was written) owns the special chunks/no-LLM workflow. Resolve that checkout through [Internal repo paths](../../Setup/internal_Repo_Paths.md). The global copy is not the current service-path authority.
- [OpenViking](https://github.com/volcengine/OpenViking) declares AGPL-3.0 in the reviewed source/wheel. Adoption needs an explicit licence decision. Its [resource API](https://docs.openviking.ai/en/api/02-resources) documents `vectors_only`; [retrieval API](https://docs.openviking.ai/en/api/06-retrieval) distinguishes direct `find` from planned `search`. Local storage and local embedding are separate choices; its built-in local GGUF preset in the reviewed source is Chinese BGE, not our E5 benchmark. We used an actual E5 CPU bridge instead.
- [Needle SDK](https://github.com/cactus-compute/needle) and the [Needle model card](https://huggingface.co/Cactus-Compute/needle3) declare Apache-2.0. The [launch page](https://cactuscompute.com/needle) advertises embeddings/mobile deployment. The pinned SDK and measured native files determine actual size/support. Rebuilding the native engine from source was not established in this trial.
- [Multilingual E5 model card](https://huggingface.co/intfloat/multilingual-e5-small) declares MIT and lists the language coverage. Its query/passage prefixes and mean pooling matter; language coverage does not prove quality on religious text.
- [Meilisearch's supplied-vector API](https://python-sdk.meilisearch.com/meilisearch.models.html#meilisearch.models.embedders.UserProvidedEmbedder) and [hybrid ranking](https://github.com/meilisearch/documentation/blob/main/capabilities/hybrid_search/advanced/custom_hybrid_ranking.mdx) explain the tested configuration. Installations owns code/licence/deployment facts in `Project_Manag/Docs/Investigation/Search/Meilisearch/`; its earlier documentation-site timings are not reused as Tatmain measurements.
- [SQLite FTS5](https://www.sqlite.org/fts5.html) documents Unicode61, diacritic removal and BM25. This trial ran a real desktop FTS5 table. Native build availability and non-Latin normalization still need an app-specific contract.

## Ownership and next work

Keep **this evaluation, the fixture, measured evidence and the Tatmain decision here**. The Unfair repository (then Ludo) retains its memory protocol, existing banks and maintained Hindsight service. Installations retains reusable installation/operations instructions. If a server is selected later, move only the generic operational workflow there and link it from here; do not scatter copies of this comparison across repos.

**N5 implemented 2026-10-25:** native accent/script-aware lookup now searches installed translations with exact source/offset mapping, bounded indexing/cache work and translator attribution, using the existing design. The [implementation decision](../../Decisions/translation_Search.md) owns compile evidence and the remaining phone/iOS checks. Semantic search still needs a separate small-model/quantization comparison, a representative source-approved relevance set and Android/iOS measurements before a product commitment. Hindsight and OpenViking are not app dependencies.
