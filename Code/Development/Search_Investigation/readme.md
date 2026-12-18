# Search investigation tools

Repeatable synthetic CPU search trials and the small runtime bridges they need.
[Search investigation](../../../Project_Manag/Docs/Investigation/Search/linker_Search.md) links to the app decisions, repeatable commands and comparative evidence in Installations.
Use `run.py` for experiments and `check.py` for source/docs checks; `Trials/` compares engines, `Runtime/` owns CPU encoding and process lifetime, and `common.py` enforces fixture and source-fidelity contracts.

`Shared_Index/` measures the marginal cost of adding a search index to an already populated Meilisearch process and compares compact E5 with the release model from Answer Lookup. See [Shared Meilisearch](../../../Project_Manag/Docs/Investigation/Search/shared_Meilisearch.md) for the commands and interpretation.

[`Offline_Encoders/`](../../../Project_Manag/Docs/Investigation/Search/offline_Encoders.md) compares compact E5, Bekko and original E5, checks agreement across translations in memory and measures the native encoder and EdgeVDB on Android.

[`Topic_Search/`](../../../Project_Manag/Docs/Investigation/Search/topic_Search.md) compares BM25, Bekko and combined rankings on searches by subject and checks discovery of topic labels.

[`Topic_Search/Direct/`](../../../Project_Manag/Docs/Investigation/Search/direct_Retrieval.md) compares specialist weights, neighbouring results and query training.

[`Topic_Search/Expansion/`](../../../Project_Manag/Docs/Investigation/Search/query_Expansion.md) generates search terms on Android and measures their effect on retrieval on Linux. The instructions cover temporary downloads and cleanup.
