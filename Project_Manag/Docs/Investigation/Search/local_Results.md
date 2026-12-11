# Local search results

Measured 2026-10-25 on javPc, Intel i5-1235U, Linux x86-64, CPU only. No GPU, language-model service, paid API or production deployment was used. All nine retrieval profiles completed. The app, design and imported assets are unchanged. See the [method](requirements_And_Method.md) before interpreting these numbers and [deployment recommendation](engines_And_Deployment.md) before choosing a package.

## Quality and latency

One synthetic corpus, 24 documents and 25 queries. Scores below cover the 23 positive queries; the other two deliberately have no answer. This set deliberately includes many semantic queries and does not measure the frequency of real reader searches.

| Profile | Relevant first | Relevant in first three | Median query | Timing includes |
| --- | ---: | ---: | ---: | --- |
| Existing substring contract, expanded to all fixture documents | 3/23 | 3/23 | 0.02 ms | Full local matching |
| SQLite FTS5, Unicode61 accents removed, OR terms/BM25 | 13/23 | 15/23 | 0.02 ms | Full local matching |
| Meilisearch 1.55.0 lexical | 10/23 | 10/23 | 0.89 ms | Loopback search API |
| Hindsight 0.10.2, existing Ludo chunks/E5/FlashRank profile | 13/23 | 16/23 | 75.84 ms | Embedding, retrieval, reranking and API |
| Needle 3 embeddings, Python SDK 3.2.8 / engine 3.3.3 | 11/23 | 16/23 | 45.70 ms | CPU embedding, worker IPC and cosine scan |
| E5 directly through ONNX Runtime 1.30.0 | 19/23 | 20/23 | 7.52 ms | CPU embedding and exact cosine scan |
| OpenViking 0.5.2 embedded vector layer + E5 | 19/23 | 20/23 | 0.11 ms | Vector lookup only; encoding excluded |
| OpenViking 0.5.2 HTTP `vectors_only` + E5 | 19/23 | 20/23 | 31.85 ms | CPU embedding, API retrieval and source reads |
| Meilisearch 1.55.0 hybrid, E5 vectors, ratio 0.5 | 19/23 | 20/23 | 1.59 ms | API lookup only; encoding excluded |

The 1.59 ms hybrid number is not a complete semantic-query time. The standalone E5 query encoder measured 7.52 ms median separately; combining medians is only a rough planning estimate, not an end-to-end benchmark. OpenViking's HTTP row actually includes its encoder bridge.

Meilisearch lexical recovered both typos in the first result. E5 recovered both within three, one first; Hindsight's existing profile and Needle recovered neither within three. On four multilingual queries, E5/OpenViking/Meilisearch hybrid placed all four first, Hindsight three and Needle two. On the two queries restricted to non-English documents, E5/OpenViking/Meilisearch hybrid found both first; Hindsight and Needle found neither within three.

All semantic profiles returned results for **both unrelated queries** with their untuned thresholds. E5 still missed three positive paraphrases within three results. This rules out presenting the nearest result as an authoritative answer. The current English TinyBERT reranker is one plausible cause of Hindsight's multilingual losses, but that is an inference, not a controlled reranker ablation. These figures assess this profile, not every Hindsight configuration.

Every returned text matched its fixture exactly. OpenViking also preserved all 24 source strings and IDs after closing and reopening the vector store. This proves the synthetic source contract, not fidelity of every parser or a future Quran import.

## Memory and artifacts

| Component | Measured footprint | Scope |
| --- | --- | --- |
| Direct E5 process | 811 MiB resident, 891 MiB high-water | Includes Python, tokenizer and CPU encoder |
| Hindsight API | 1,195 MiB resident, 1,477 MiB high-water | Database memory is additional |
| OpenViking HTTP server | 488 MiB resident after queries | Separate E5 process about 812 MiB; combined RSS about 1,300 MiB excluding client |
| Meilisearch | 274 MiB resident, 276 MiB high-water | Encoder excluded; capped to one indexing thread / 256 MiB indexing budget |
| Needle Python + worker | 135 MiB summed resident | Parent 35 MiB plus worker 100 MiB; not a native phone measurement |
| OpenViking embedded vector-only process | 70 MiB high-water | Excludes its embedding model; not the HTTP-server footprint |

RSS can double-count shared pages. These are snapshots/high-water values, not PSS or a phone memory budget. The Hindsight service was already compiled/configured by Ludo; this study reused its runtime and cached model, with an isolated `tatmain-synthetic-search-20261025` bank. Other banks were not edited.

The exact E5 ONNX artifact is **470,268,510 bytes**, plus a **17,082,730-byte** tokenizer. Needle's downloaded full-depth weights are **35,335,380 bytes**, and the Linux library is **1,590,584 bytes**. Those measured files differ from the 8–29 MB size range on Needle's launch page; always budget the pinned artifact, not a headline.

E5 emits 384-dimensional vectors; this Needle artifact emits **3,072-dimensional vectors**. At 10,000 source records, uncompressed float32 vectors alone cost about **14.6 MiB** for E5 or **117.2 MiB** for Needle, excluding IDs/text/index overhead. A small model does not necessarily produce a small search pack.

Needle publishes Android arm64 and iOS arm64 static libraries and the C header at the tested model revision. The listed libraries are 2,177,676 and 1,501,688 bytes respectively. Availability was checked; linking/running them inside Tatmain was not tested.

## LLM-free behavior and local hosting proof

- **Hindsight:** chunks retention, ONNX E5 embedding and FlashRank retrieval ran without an internal LLM. Extraction, observations and reflection stayed disabled. It retrieves curated chunks here, not learned or generated religious facts. Its larger agent-memory feature set was not tested.
- **OpenViking:** real HTTP ZIP upload, `add_resource(processing_mode="vectors_only")`, and `find(read_content=true)` completed with no VLM configured. The ingestion report records 24 embedding jobs, zero semantic jobs and no errors. There were no generated L0/L1 summaries or session-memory extraction tests. A real local E5 encoder answered embedding API calls; no fake language-model provider was used.
- **Caddy 2.11.1:** a local static synthetic vector pack downloaded with matching SHA256, byte-range retrieval returned 206, and the downloaded source records remained usable after the server stopped. The pack was 204,677 bytes in JSON. This tests delivery and retained data, not a native mobile search UI or production TLS. No public route was created.

Wrong turns worth preserving: OpenViking's HTTP API rejects a raw host filesystem path with 403. Upload a snapshot through `temp_upload`, then pass `temp_file_id`; the test uses a ZIP. Ludo's maintained service lives under `Game_Dev/Code/Workspace/Hindsight` and state under `Local_State/Hindsight_Trial`; the globally installed skill still names old Scratch paths. `hindsight-api-slim`, not `hindsight-api`, is the installed distribution name. This machine's ripgrep lacks PCRE2; plain Rust-regex searches worked. Meilisearch creates its default dump directory in the process working directory, even without making a dump: the trial now explicitly places both dumps and snapshots in Scratch.

## Repeat the study

The [runner](../../../../Code/Development/Search_Investigation/run.py) owns the sequence and checks the Hindsight launch receipt/profile before using it. It refuses mixed fixture hashes. Run from the Quran repo root on javPc:

```sh
uv venv --python 3.12 Scratch/Investigation/Search/Runtime
uv pip install --python Scratch/Investigation/Search/Runtime/bin/python -r Code/Development/Search_Investigation/requirements.txt
```

Use the existing Hindsight setup of the Unfair repository (called Ludo when this ran), not a first-party clone under `Repos/`. Start its maintained service only when its status says it is stopped:

Resolve `Unfair_Code` in [Internal repo paths](../../Setup/internal_Repo_Paths.md). On javPc:

```sh
unfair_code=/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/03_Apps/05_Games/03_Unfair/01_Unfair_Code
uv run --no-project --python "$unfair_code/Local_State/Hindsight_Trial/Runtime/.venv/bin/python" "$unfair_code/Tools/Workspace/Hindsight/service.py" status
```

`start` and `stop` take the same script/interpreter as `status`; stop only a service started for this investigation.

```sh
uv run --no-project --python Scratch/Investigation/Search/Runtime/bin/python Code/Development/Search_Investigation/run.py \
  --unfair-code "$unfair_code" \
  --sources /home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/01_Projects/07_Infrastruc/01_Installations/Repos/Search \
  --meili-binary /home/jav/Progs/meilisearch/meilisearch-linux-amd64 \
  --caddy-binary /home/jav/.local/bin/caddy
```

The runner starts isolated OpenViking/encoder, Meilisearch and Caddy children on loopback ports 19541–19544 and stops them in `finally`. Hindsight uses its existing 18788/18789 service, with the dedicated fixture bank. Models and temporary logs stay in Scratch; the borrowed E5 cache stays read-only. Top-level packages are pinned; the complete observed transitive environment and model hashes are in the [durable evidence](local_Evidence_20261025.json). Reuse the evidence before repeating a run. Transitive versions may drift on a fresh install.

Use `--only e5 openviking_vector openviking_api` after changing those adapters; selected runs deliberately do not replace full-run durable evidence. After the explicit tensor/source-field guards were added, these three affected trials passed again with unchanged quality. No broader app test was run.

`uv run --no-project Code/Development/Search_Investigation/check.py` repeats the research-only type check (basedpyright 1.40.2, basic mode, investigation interpreter) and local documentation-target check without starting services. Both passed on 2026-10-25: zero typing errors/warnings and 36 local links across eight documents. Fragment anchors and external link availability are outside that checker.

Cleanup verified 2026-10-25: the Hindsight API and PostgreSQL were stopped through Ludo's maintained lifetime-checked script; loopback ports 18788, 18789 and 19541–19544 were all closed. Fixture bank data remains available for repeating the study. The original Ludo banks and production services were not changed.

Source revisions of this run (the shared clones in `Installations` are at the latest state, and `--sources` records whatever they hold, so check them against these before comparing): Hindsight `d863f78aa24408583d69bbc32203649fc6fc230a`, OpenViking `4ab22a4923452362b60aef2826c2083ce36168d2`, Needle SDK reference `b4fc11b04f1852888d375c8c6dfbaca44572d014`, Needle artifacts `d6c7d6a2e9655505e0f8e23339356dd1705900eb`, E5 `614241f622f53c4eeff9890bdc4f31cfecc418b3`. Final fixture SHA256: `8a615c957589945b651b8bc4f8cafc78f5a6f0c70a5a3d27777786de4940e139`.
