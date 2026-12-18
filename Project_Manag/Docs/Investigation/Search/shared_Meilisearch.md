# Shared Meilisearch for Tatmain

This 2026-11-29 study measures a new Tatmain-sized index beside existing indexes and compares direct vector search with hybrid search on the same vectors. The workload uses ordinary synthetic help text. The [text boundary](../../Decisions/quran_Text_Boundary.md) and [retrieval contract](requirements_And_Method.md) govern future relevance evaluation and source display.

## Server and measurement scope

The benchmark runs on javPc, loopback only, with Meilisearch 1.55.0 and the documented g12 indexing settings of one worker and a 256 MiB indexing budget. The production service reported the same version, approximately 212 MiB current cgroup memory and 381 MiB lifetime peak in a read-only snapshot. Answer Lookup reported 72 MiB current cgroup memory. These are different memory measures from local PSS, and the local proxy is not a copy of the live indexes.

The local baseline holds three keyword indexes of 1,411 synthetic records each. The added index first holds 24,944 records and then 49,888, corresponding to four and eight translation sources at one record per ayah. The keyword and hybrid runs index the same text and filterable source/language fields. The hybrid runs also ingest one 384-dimensional float vector per record. The scale fixture perturbs embeddings of known synthetic help topics to create distinct unit vectors. Text length, vocabulary and vector density in the real corpus can change the result.

PSS counts each process's proportional share of shared pages. Build peaks were sampled every 50 ms. Warm memory follows the same sequential query cycle and one second idle. We report both the process that just indexed the records and a fresh process opening that same database. The latter separates the loaded index from memory retained after indexing. It does not require a production restart to take this measurement. Batch wall times include synthetic data generation, serialization and task polling. Search latency is warm loopback API time with a supplied vector.

## Marginal index cost

Ranges are from two paired rounds in opposite order. Each number adds to that round's warmed baseline of about 140 MiB PSS. The peak at eight sources is measured while adding four sources to an index that already holds four. Encoder memory is separate.

| Added records | Index | Warm after local reopen | Warm immediately after import, same process | Peak during import | Added disk allocation |
| ---: | --- | ---: | ---: | ---: | ---: |
| 24,944 | Keyword | +7 MiB | +106–117 MiB | +106–117 MiB | +28 MiB |
| 24,944 | Hybrid | +67–68 MiB | +257–263 MiB | +274–275 MiB | +90 MiB |
| 49,888 | Keyword | +8 MiB | +126–136 MiB | +135–151 MiB | +52 MiB |
| 49,888 | Hybrid | +124–128 MiB | +348–354 MiB | +367–369 MiB | +172 MiB |

The hybrid batches took 44–48 seconds for the first four sources and 78–81 seconds to extend to eight. Loaded pages and retained allocations make the build phase substantially more expensive than a reopened index. The indexing budget limits the indexer's working allocation, and the process as a whole can exceed it. The retained measurement deliberately covers the short window after the last batch, so its long-term decay on an existing production process remains unknown.

On the same synthetic vector matrix, a single-threaded exact scan with optional language masking and top-three selection measured 1.86 ms median at 24,944 rows and 4.00 ms at 49,888. Meilisearch hybrid measured 2.42–2.68 ms and 2.35–3.48 ms respectively over local HTTP. These measurements exclude encoder and client network time and exercise a warmed index with sequential queries. At four sources the direct scan is a competitive control. At eight the server index has a small measured retrieval-time advantage on this workload.

## Encoder reuse

Answer Lookup's `shallow11e` is an 11-layer int8 multilingual E5-small with a compact vocabulary. Its `backbone.strip_head` already separates the encoder from the learned answer layer. The probe verifies the two frozen inputs against the sibling builder's checks, strips the layer and runs the existing SentencePiece, ONNX Runtime and unit-vector code. Passage embeddings use `passage: ` and queries use `query: `. The fitted 53-answer release model produces 437 dimensions (384 plus 53 answer coordinates). Its model, tokenizer and vectors are tied to the Rishta lookup. The service's public answer contract returns answer IDs and scores. Reuse the backbone and runtime implementation, and compute new passage and query embeddings in the same model space for Tatmain.

The fresh compact artifact produces 384-dimensional unit vectors. It is 33,970,400 bytes with a 760,206-byte tokenizer. A fresh Python process loading this artifact reproduced every fixture query vector exactly. It measured 108 MiB warm PSS, 125 MiB peak RSS and roughly 6 ms median query encoding on javPc across 75 short queries. This process includes Python and ONNX Runtime. A Tatmain Rust service and a phone still need their own memory and latency numbers.

## What meaning-based retrieval adds

The same 25 synthetic prompts from the original [method](requirements_And_Method.md) cover 23 answerable and two unrelated queries. Here `0.5` combines keyword and vector rankings. The direct control and Meilisearch use the same stored vectors per model.

| Model | Direct first / first three | Hybrid 0.5 first / first three |
| --- | ---: | ---: |
| Original multilingual E5-small | 19 / 20 | 19 / 20 |
| Compact Answer Lookup backbone | 16 / 21 | 16 / 21 |
| Answer Lookup model with its Rishta layer | 14 / 18 | 16 / 18 |

Keyword search alone scored 10 / 10. With the compact backbone, hybrid at 0.5 and direct search returned the same ordered results for all 25 queries. A 0.2 semantic ratio gave the original E5 one extra first-place match and left the compact backbone's counts unchanged. Every vector-bearing setting returned hits for both unrelated queries. These results show model and ranking behavior on help text. Translation relevance, language coverage on Tatmain's sources and a sensible no-result rule remain open.

The shared instance offers index maintenance, filters, typo tolerance and one keyword/vector query. For four sources these are the main reasons to reuse the instance. Compact E5 relevance stays level with the direct scan on this fixture. A later decision about online hybrid search depends on a source-approved test set and the trade between missed matches and misleading suggestions.

## Reproduce locally

The [shared-index tools](../../../../Code/Development/Search_Investigation/Shared_Index/) use the Answer Lookup repository's cached `Cache/Venv`, checked study and release bundle and this project's cached original E5 fixture vectors. If the original vectors are missing, build them with the [original study](local_Results.md). Give each run an unused Scratch folder. The benchmark owns its local database and processes.

```sh
lookup_repo='/path/to/13_Answer_Lookup'
run_dir=Scratch/Investigation/Search/Shared_Index/new-run
tool_dir=Code/Development/Search_Investigation/Shared_Index
mkdir -p "$run_dir/Checked"

for mode in compact fitted original; do
  uv run --no-project --python "$lookup_repo/Cache/Venv/bin/python" python "$tool_dir/model_probe.py" \
    --answer-repo "$lookup_repo" --mode "$mode" --output "$run_dir/$mode.json" || exit
done

for mode in compact fitted; do
  uv run --no-project --python "$lookup_repo/Cache/Venv/bin/python" python "$tool_dir/model_probe.py" \
    --answer-repo "$lookup_repo" --mode "$mode" --output "$run_dir/Checked/$mode.json" || exit
done
uv run --no-project --python "$lookup_repo/Cache/Venv/bin/python" python "$tool_dir/model_probe.py" \
  --answer-repo "$lookup_repo" --mode compact --output "$run_dir/Checked/runtime_vectors.json" \
  --save-backbone "$run_dir/Checked/compact.onnx"
uv run --no-project --python "$lookup_repo/Cache/Venv/bin/python" python "$tool_dir/encoder_runtime.py" \
  --answer-repo "$lookup_repo" --model "$run_dir/Checked/compact.onnx" \
  --pack "$run_dir/Checked/runtime_vectors.json" --output "$run_dir/Checked/runtime.json"

env OPENBLAS_NUM_THREADS=1 uv run --no-project --python "$lookup_repo/Cache/Venv/bin/python" python "$tool_dir/benchmark.py" \
  --binary /home/jav/Progs/meilisearch/meilisearch-linux-amd64 --vector-dir "$run_dir" --output "$run_dir/Measured"
env OPENBLAS_NUM_THREADS=1 uv run --no-project --python "$lookup_repo/Cache/Venv/bin/python" python "$tool_dir/exact_scan.py" \
  --pack "$run_dir/compact.json" --output "$run_dir/exact.json"
uv run --no-project "$tool_dir/summarize.py" --run-dir "$run_dir" --output "$run_dir/evidence.json"
```

[Recorded numeric evidence](shared_Meilisearch_2026-11-29.json) includes rankings by synthetic query ID, model fingerprints, encoder parity, and the per-round memory readings. The local benchmark listener closed after the two rounds.
