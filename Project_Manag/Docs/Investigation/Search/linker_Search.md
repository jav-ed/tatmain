# Search investigation

The October engine comparison used synthetic app help. A separate offline study now compares reference retrieval across three read-only translations and uses synthetic inputs on Android. All research stays outside the app. The [text boundary](../../Decisions/quran_Text_Boundary.md) and [honoring the words of Ar-Rahman](../../Brand/honoring_The_Quran.md) govern every study.

**Offline semantic search research** lives in `Installations` at `Project_Manag/Docs/Investigation/Search/Quran/linker_Quran.md`. It owns the comparative method, archived results, papers and phone measurements. Resolve the checkout through [Internal repo paths](../../Setup/internal_Repo_Paths.md).

**[Direct semantic search is shelved](../../Decisions/translation_Search.md#direct-semantic-search-is-shelved) (2026-12-13).** The comparison of specialist models, context and training is in `Installations` at `Project_Manag/Docs/Investigation/Search/Quran/direct_Retrieval.md`. The runners below preserve the experiments for reference.

Tatmain keeps its product requirements, implementation decisions, experiment code, original run reports and reproduction instructions here. The Hindsight memory trial belongs to `Unfair_Code`, called Ludo in the earlier reports.

- [Requirements and method](requirements_And_Method.md): retrieval contracts, synthetic relevance cases, measurements and what a desktop trial cannot establish about sacred text or phones.
- [Local results](local_Results.md): pinned versions, measured quality, latency, memory, failures and repeatable commands. A vector-layer result and a full resource-ingestion result are reported separately.
- [Engines and deployment](engines_And_Deployment.md): what each candidate provides, native mobile versus server execution, Caddy's role, licences and the recommendation for N5.
- [Shared Meilisearch](shared_Meilisearch.md) compares incremental index memory on a local copy of the server settings, the reusable compact E5 backbone, and direct versus hybrid ranking.
- [Offline encoders and EdgeVDB](offline_Encoders.md) documents the pinned inputs, local comparison, Android probes and cleanup.
- [Searching by subject](topic_Search.md) documents the offline AyaTEC comparison, local prompts, reference judgments, temporary inputs and cleanup.
- [Direct retrieval](direct_Retrieval.md) documents the comparison without a catalogue, including the two English E5 models, neighbouring scores, projection and final-block training.
- [Tiny models on Android](query_Expansion.md) describes the isolated keyword generator, matched desktop evaluation and removal of the temporary files.
- [Offline milli prototype](milli_Prototype.md): the owner's isolated Rust-library experiment against optimized Kotlin, exact source/offset checks, native build and comparison evidence, with application search kept in place.
- [Milli limitations](milli_Limitations.md): pinned-source investigation of prefix/substring differences, the existing experimental `CONTAINS` path and its 468-byte facet bound, measured corpus exposure and candidate remedies. Separates possible remedies from completed engine proof.

N5 native forgiving search was implemented on 2026-10-25 with the existing design. Its [decision](../../Decisions/translation_Search.md) owns the matching rules, source integrity, cache/cancellation limits, compile evidence and remaining phone/Mac verification. The original measurements here concern synthetic retrieval. The later milli experiment compares actual derived translation keys through isolated Linux/Android components; neither is a physical-phone UI benchmark of the shipped path.

The experiment code is in `Code/Development/Search_Investigation/`. Downloaded models, Python environments and disposable logs go to ignored `Scratch/Investigation/Search/`. Archive selected comparative outputs with the study in `Installations`. Third-party source clones are recorded in [Reference repos](../../Setup/repos_List.md).
