# Liquid LFM3 assessment

**Checked 2026-10-28:** the owner's [LFM3 article](https://www.liquid.ai/blog/lfm3), published 2026-10-27, led to a small local comparison, a configuration audit and an original-weight reference control. **The CPU float32 reference does not improve this clip: 9/19 unambiguous exact anchors, versus 11/19 with corrected Q4/Jinja and 18/19 in the saved Whisper baseline.** The initial compatibility-template setup was flawed, so those first results cannot support a model-wide rejection. Keep Whisper as the current rough-anchor baseline; this LFM3 path exposes no word/ayah timestamps. No generated text or timings were adopted by the app.

**Owner direction, 2026-10-28:** return to Cloudflare and remove the local LFM3 downloads. Weights, native/isolated runtime and clean reference clones were removed; original inputs, all experiment outputs and source-controlled tooling remain. The [removal record](../lfm3_Speech.md#owner-requested-removal) owns the verified scope and receipt. Commands below describe the retained experiment; they do not authorize downloading or running it again.

## What the first-party material establishes

- The [LFM3-Audio-2B card](https://huggingface.co/LiquidAI/LFM3-Audio-2B) lists Arabic speech, ordinary ASR, a 32K-token context and GGUF/llama.cpp inference on CPUs as well as GPUs. Its LiveASR mode is currently English-only.
- The card's transcription example returns text. Neither that card nor the article establishes word/ayah timestamps or Quran-recitation alignment quality. Its reported multilingual ASR average excludes Arabic.
- The [text model card](https://huggingface.co/LiquidAI/LFM3-1.7B) advertises about 1 GB at four-bit precision. That is not a measured complete audio-model runtime budget for our app.
- The audio card labels its licence `lfm1.0`. Its initial licence link failed; the actual pinned repository licence was subsequently read, as recorded below. Open weights alone do not settle distribution rights.

## Fit for this project

The documented CPU route motivated the comparison below; Q4 CPU, partial NVIDIA execution and the native original-weight CPU reference are now measured on one clip. Larger recordings, phonetic timing quality, other checkpoints/quantizations and mobile-device effects remain unmeasured.

The separate [ordinary-text speech experiment](../lfm3_Speech.md) owns Arabic/German/English TTS samples. These recognition scores do not measure synthesized-speech quality.

Any further comparison needs permitted audio, unchanged Arabic and [complete-response retention](../../Setup/Cloudflare/retention.md#persistent-paid-response-cache-and-original-inputs), with manual ayah review before adoption. The local experiment does not resume paid calls or add generated text to the app.

## Authorized local comparison

**Owner request, 2026-10-28:** suggest the file tree, check the licence before acquisition, and run a small local comparison using the same permitted clip. Use the complete 18.8081875-second Raad Al-Kurdi surah 112 sample from the [Whisper pilot](cloudflare_Turbo.md). Keep Arabic unchanged, retain all model output and use the existing Whisper results without another Cloudflare call.

Proposed ownership: `Timing/Evaluation/Lfm3/` holds a pinned acquisition manifest, download command, bounded CPU runner and offline report; existing preparation/reference/comparison helpers remain shared. Private weights live in `Local_Data/Audio_Timing/Models/Lfm3_Audio/<revision>/`; each local run has `Request/`, `Response/`, `Analysis/` and `Reviews/` below `Local_Data/Audio_Timing/Liquid/Lfm3_Audio/<run-id>/`. Raw recognized text stays private and never becomes app text. No existing files need to move for this experiment.

The licence/runtime/resource checks below preceded execution. The local comparison authorization does not resume the broader Cloudflare cohort or the full-recording request.

## Licence and hardware check

**2026-10-28:** read the actual [GGUF licence](https://huggingface.co/LiquidAI/LFM3-Audio-2B-GGUF/blob/642697a5597a675cb819ed236ac415c1e60a4f6f/LICENSE), not just its card label. The private noncommercial research comparison is permitted. Redistribution requires the licence and applicable notices; commercial use above the defined USD 10 million annual-revenue threshold needs separate terms. This is the custom LFM Open License v1.0, not MIT/Apache. Both base and GGUF repositories contain the same 10,574-byte licence, SHA-256 `4d28ca14dedc0b3d0fcc2b3339f0e79931faa33874f3d24f522183a8fc70068c`. No app bundling or weight redistribution is selected.

The pinned Q4_K_M language weights are 1,099,626,016 bytes; the Q8 audio projector adds 337,862,080 bytes. The [model manifest](../../../../Code/Development/Assets/Timing/Evaluation/Lfm3/model.json) records revision `642697a5597a675cb819ed236ac415c1e60a4f6f` and upstream LFS SHA-256 values. llama.cpp `b11960`, commit `8642541b255bfb5dc39cd351a178be09013a55d6`, is the card's documented compatible release. Its runtime is MIT; keep the unchanged release notices. The pinned Vulkan/CPU archive avoids a global install or new CUDA toolkit.

The owner corrected the earlier no-GPU assumption. javPc has Intel Iris Xe and an NVIDIA GeForce MX550 with 2,048 MiB VRAM, compute capability 7.5, driver 575.64.05. At inspection, NVIDIA reported 1,677 MiB free, 6 MiB used, and additional reserved memory. System RAM had about 19 GiB available. These are snapshots, not available-memory promises. Compare one CPU run with one deliberately partial NVIDIA offload if the runtime exposes that device; keep the audio encoder on CPU, record actual memory and never silently switch execution mode after a failure.

## Local workflow

`acquire.py` uses the existing `Assets/Acquisition/transfer.py` pipeline for progress and validator-based resume, then requires the pinned byte count and full SHA-256. A complete cache is reused only after verification. Weights/licence remain read-only; the verified runtime archive is extracted into a fresh private folder with Python's data filter, and installed files get a checksum receipt. Interrupted extraction is retained for inspection. No global install or automatic alternate model/runtime is allowed.

```sh
uv run Code/Development/Assets/Timing/Evaluation/Lfm3/acquire.py --execute
uv run Code/Development/Assets/Timing/Evaluation/Lfm3/acquire.py --verify
uv run Code/Development/Assets/Timing/Evaluation/Lfm3/acquire.py --probe
```

Use the original complete analysis WAV and receipt from the first Whisper pilot. `run.py` verifies their exact identities and source manifests, pins audio/Arabic/published times/API input in the persistent vault, checks native CLI flags/devices, and defaults to a preflight without inference. Choose a new run ID:

```sh
uv run Code/Development/Assets/Timing/Evaluation/Lfm3/run.py \
  --audio Scratch/Audit/Cloudflare_Timing_20261027/input/clip.wav \
  --input-receipt Scratch/Audit/Cloudflare_Timing_20261027/input/provenance.json \
  --backend cpu --run-id new_short_cpu
```

Append `--execute` for an authorized local inference. The corrected runner uses the embedded full Jinja template by default (`--jinja`); `--compatibility-template` is only an explicit diagnostic reproduction of the initial setup. For the separately selected NVIDIA trial use `--backend nvidia-vulkan --gpu-device Vulkan0`; enumerate devices first rather than assuming that index. The pilot requests 12 GPU layers, four CPU threads, a 4096-token context, at most 256 generated tokens, temperature/seed zero and CPU audio encoding. It refuses inadequate free RAM/VRAM and monitors a 6 GiB RSS / 600-second wall-clock bound. The exact invocation/runtime identity is retained in `Request/`.

Native stdout and stderr are streamed directly to private files before text decoding or comparison. `Response/receipt.json` records exit/completeness, byte counts and SHA-256; errors/partial output remain in place and cannot trigger a retry. GPU samples are retained separately. Source audio, clip and imported Arabic are verified again afterwards. Existing run IDs are never overwritten. The readable private `transcript.txt` is byte-identical to native stdout; it never becomes Quran source text.

`report.py --run Local_Data/Audio_Timing/Liquid/Lfm3_Audio/RUN_ID` performs offline exact matching against the unchanged source and saved Whisper baseline. `--name NEW_NAME` retains another analysis without overwriting one; optional `--proof` exports only checked numeric/reference data under this investigation's `Reference/`. Source punctuation/letters/diacritics are never normalized, and missing timestamps are not manufactured.

## Observed results

The exact clip SHA-256 is `98d06e302126905393a77dcdb5a47f6df9362d95e0aa9193189f72d3d81d2c9c`, duration **18.8081875 seconds**. All successful runs used this same permitted original and unchanged reference. The initial two compatibility-template requests used the same text settings and returned 22 whitespace-delimited units, including recognition substitutions and a Latin fragment. Neither had source/model combining marks or model punctuation, so those initial low scores were not explained by those formatting differences.

| Run | End-to-end seconds | Peak process RSS | Exact sequence matches | Unambiguous exact source anchors |
| --- | --- | --- | --- | --- |
| Initial LFM3 CPU, compatibility template | 8.012 | 2.395 GiB | 7/19 | 5/19 |
| Initial LFM3 partial NVIDIA Vulkan, compatibility template | 12.262 | 1.778 GiB | 7/19 | 5/19 |
| LFM3 CPU, full Jinja template with verbose audit logs | 13.013 | 2.395 GiB | 11/19 | 11/19 |
| LFM3 native original weights, CPU float32, text-only controls | 27.032 | 11.472 GiB | 10/19 | 9/19 |
| Saved Whisper turbo baseline | Separate prior remote call | Not locally measured | 18/19 | 18/19 |

- [CPU numerical proof](Reference/Lfm3_20261028/cpu.json): exact source/input identities, native-output checksums, resource measurements and source-index matches without transcript strings.
- [NVIDIA numerical proof](Reference/Lfm3_20261028/nvidia.json): the same evidence plus explicit requested offload and observed GPU allocation/activity, with its measurement limits.
- [Full-template numerical proof](Reference/Lfm3_20261028/jinja.json): the same clip/reference, corrected template, native-output checksums and improved lexical matches; verbose diagnostics add overhead, so this is a quality control rather than a speed comparison.
- [Float32 reference numerical proof](Reference/Lfm3_20261028/reference_fp32.json): original-weight identity, verified loaded precision/packages, every returned generation field, exact input/output identities, resources and strict lexical comparison. The detailed control and retained warning inspection are below.

Both local native transcripts are byte-identical: SHA-256 `c6b3249051f4141d0407b5d1eed29f7d0d342a929a183adcf4f58378359d1852`. Raw stdout, full stderr, receipts, immutable input references, comparison reports and GPU samples remain in the private runs `same_clip_cpu_v2_20261028` and `same_clip_nvidia_20261028` below `Local_Data/Audio_Timing/Liquid/Lfm3_Audio/`. The earlier `same_clip_cpu_20261028` launch failed before inference because this experimental CLI rejects `--simple-io`; its zero-byte stdout and 37-byte error were retained. The runner now validates flags against native help before inference; neither `--simple-io` nor `--no-display-prompt` belongs to this CLI's supported flags.

NVIDIA samples rose from 6 to **897 MiB used**, leaving at least **786 MiB free**, and reached 38% utilization. These are one-second whole-card samples, not exclusive process accounting or a guaranteed precise peak. The saved invocation requested 12 layers; this build's normal logs omit the exact offloaded-layer count, so the report records that count as unverified and retains the Vulkan graph/device warning plus allocation/activity evidence. Partial execution disabled unsupported Flash Attention; the audio encoder stayed on CPU. Full-model VRAM fit, alternative offload levels and Intel GPU performance were not tested.

One run per backend does not establish steady-state speed: loading, GPU initialization/shader work and monitoring overhead are included. The ASR frontend warns that audio input is experimental. The result applies to this quantization/runtime/clip, not every LFM3 checkpoint or Arabic task. This CLI emitted text only, so it did not provide the candidate word/ayah timings required to replace Whisper. No Cloudflare inference, app change, emulator, GPU driver change or unit/JUnit test was performed.

## Configuration audit after the owner's challenge

**2026-10-28:** the owner's question about configuration and Arabic LoRA exposed a real gap in the initial evaluation. The pinned llama.cpp `common/arg.cpp` disables Jinja by default for its experimental multimodal CLI. That route used compatibility ChatML. Native diagnostics also report `tokenizer.ggml.add_bos_token=false`; the [upstream full template](https://huggingface.co/LiquidAI/LFM3-Audio-2B/blob/9d49701c372d6011d900f6abb40c6b296fb706dd/chat_template.jinja) explicitly renders the beginning-of-text token. The corrected native trace confirms it is now present. The card's basic CLI example did not explicitly enable Jinja, so merely following that example was insufficient to establish prompt parity.

One new CPU request enabled the embedded full template on the exact same clip/weights and retained verbose native diagnostics. Its native transcript has 18 units, 11 exact sequence matches and 11 unambiguous source anchors, compared with the initial 22/7/5. It is retained as `same_clip_cpu_jinja_20261028` alongside the earlier runs. The original Arabic was reverified unchanged. The initial negative conclusion was too strong; the records above preserve both configurations rather than rewriting the earlier observations.

The pinned reference code agrees with our input on mono 16 kHz audio, 128 Slaney mel bins, 400-sample periodic Hann/FFT window, 160-sample hop, no centering, right padding, log floor -12 and `(log_mel + 4) / 4` scaling. The documented system instruction was `Perform ASR in Arabic.`. The reference generation config uses greedy temperature zero and repetition penalty 1.0, consistent with the selected text sampling. This is source-level contract comparison, not a numerical cross-runtime encoder-equivalence test. The reference Transformers example also explicitly suppresses speech/mixed output modes; the subsequent original-weight control below uses both controls. Precision, implementation and mode suppression change together, so this is not an isolated quantization-effect measurement.

Verbose stderr contains partial tokenizer byte pieces and is not necessarily valid UTF-8. Raw retention succeeded, but the first offline report correctly stopped on strict decoding. `report.py` now searches ASCII diagnostic metadata as bytes and decodes only the complete transcript as strict UTF-8; no replacement decoding, dropped bytes or new inference was needed to recover this report. Keep this boundary in any future audit tooling.

### Arabic adapters

`audit.py --audit-id NEW_ID` captures public Hub discovery and byte-identical pinned reference code/configuration under `Local_Data/Audio_Timing/Liquid/Lfm3_Audio/Audits/`. It downloads no model weights and runs no inference. The snapshot `configuration_20261028` retains all query bodies, URLs/counts, source hashes and date: 20 name-matched audio repositories, zero declared adapters for the exact `LiquidAI/LFM3-Audio-2B` base, and one broad `LFM3`/PEFT name match. That last result is `bytelope/consultant-title-lfm350m-distilled`, tagged as an English job-title classifier built on **LFM2.5-350M**, so it is not a compatible Arabic audio adapter.

No Arabic/Quran-specific adapter was identified in those bounded public listings and the checked official material. This does not establish absence elsewhere. Arabic is already a listed speech language; an adapter needs the correct audio checkpoint, task evidence and licence, not merely an Arabic or LFM name. A full-precision/reference-path control is more informative than selecting or training an adapter on the strength of the flawed initial setup. No adapter was downloaded/applied or trained.

## Higher-precision reference comparison

**Authorized 2026-10-28:** run the same complete 18.8081875-second permitted clip through the pinned upstream Transformers implementation and unquantized original weights, using CPU float32 as the model card prescribes for CPU. Keep the exact original Arabic authoritative and out of the prompt. Use the full upstream processor/template, greedy text decoding, `suppress_mixed=True` and `suppress_audio_out=True`. Keep every returned output field/token sequence and decoded view, plus raw process logs, model/input identities and resource measurements. No Cloudflare request or adapter training is part of this comparison.

Add a cohesive `Timing/Evaluation/Lfm3/Reference/` subfolder for pinned native model acquisition, one bounded reference worker and its comparison command. Reuse the existing raw-output capture, input vault and offline lexical report instead of duplicating the pipeline. Original-format weights stay under the existing private `Models/Lfm3_Audio/<base-revision>/`; reference run evidence uses the same `Request/`, `Response/`, `Analysis/`, `Reviews/` layout. The 2 GiB GPU does not fit this unquantized reference workload; preflight actual available system RAM before CPU execution and retain any failure rather than silently substituting a quantized model.

### Reusable native workflow

**Completed 2026-10-28:** [Reference/model.json](../../../../Code/Development/Assets/Timing/Evaluation/Lfm3/Reference/model.json) freezes the same reviewed base revision `9d49701c372d6011d900f6abb40c6b296fb706dd`. Its 22 selected source/configuration/weight files total **4,170,066,330 bytes**, without upstream demonstration recordings. The main unquantized safetensors are 4,004,729,320 bytes; the codec weights are 147,143,540 bytes. `fetch.py` reuses the common progress/resume transfer, validates immutable Git objects for small source files and upstream LFS SHA-256 for weights, and makes verified files read-only. No resource was added to the app's assets repository.

```sh
uv run Code/Development/Assets/Timing/Evaluation/Lfm3/Reference/fetch.py --execute
uv run Code/Development/Assets/Timing/Evaluation/Lfm3/Reference/fetch.py --verify
uv run --locked --python 3.12 --script Code/Development/Assets/Timing/Evaluation/Lfm3/Reference/infer.py --runtime-info
uv run Code/Development/Assets/Timing/Evaluation/Lfm3/Reference/compare.py --run-id NEW_REFERENCE_ID
```

The last command only preflights. Append `--execute` for an explicitly authorized inference and a new run ID. The default input is the exact persistent WAV/receipt from the earlier pilot, so Scratch cleanup does not break this comparison. `fetch.py --resolve` freezes a new definition only when none exists; it must not overwrite the checked-in definition. A complete cache is verified and reused, never downloaded again merely to analyse a result.

`infer.py` and its uv lock isolate **Python 3.12.14, torch 2.15.0+cpu, transformers 5.20.2, accelerate 1.15.0, librosa 1.0.0, soundfile 0.14.0 and safetensors 0.8.0**. The explicit [PyTorch CPU index](https://docs.astral.sh/uv/guides/integration/pytorch/) avoids a CUDA wheel/toolkit installation. No global or app dependency changed. `compare.py` prepares that locked environment, then starts its Python directly so the watchdog measures the actual model worker. It requires 16 GiB available RAM, uses four CPU threads, and enforces a sampled 14 GiB RSS / 600-second wall bound. The Q4 runner retains its separate 6 GiB default.

The worker loads the unchanged upstream processor/template and original weights entirely as CPU float32 with eager attention, verified for **1,977,548,032 model parameters**. The model receives audio and the documented English ASR instruction, without canonical Arabic. Text generation is greedy with repetition penalty 1.0, both speech/mixed suppression flags and a 256-token cap. Offline mode is enforced during inference. `Request/` retains the exact processed tensors, rendered input, package versions, generation configuration and executed worker/lock in addition to the input/model identities.

Every returned field (`sequences`, `audio_codes`, `sequence_lengths`, `audio_lengths`) is saved to safetensors with a JSON description **before decoding**. The full sequence view and readable transcript follow; raw stdout/stderr, stages and every response file are checksummed. A decoder or report failure can therefore be recovered offline without repeating inference. No timing is inferred from token position.

### Reference result and warnings

The successful run is `Local_Data/Audio_Timing/Liquid/Lfm3_Audio/same_clip_reference_fp32_20261028/`. It took **27.031891815 seconds** including startup/loading; generation itself took **13.435571525 seconds**. Peak completed-child RSS was **12,317,679,616 bytes (11.472 GiB)**; one-second samples reached 8,700,260,352 bytes and missed that short peak. The watchdog stayed below its selected limit; neither measurement is a mobile memory claim.

The returned sequence has **255 prompt tokens and 29 generated tokens**, ending on configured EOS ID 124900, below the cap. The readable transcript is **144 bytes and 18 units**, with **10/19 exact sequence matches and 9/19 unambiguous source anchors**. One punctuation character remains significant in this strict comparison; there are no combining marks. All four ayahs remain acoustically unreviewed. This output supplies no word or ayah timestamps, so stronger recognition alone would still not complete the alignment task.

The runtime warned about a Mistral tokenizer regex. [Transformers 5.20.2's local-loader heuristic](https://github.com/huggingface/transformers/blob/v5.20.2/src/transformers/tokenization_utils_tokenizers.py#L1389) can issue that warning when the root configuration omits `transformers_version`; this checkpoint's root identifies `lfm3_audio` and has that omission. `Reference/tokenizer.py` checks the retained run offline in its exact runtime, without loading model weights or generating text:

```sh
uv run Code/Development/Assets/Timing/Evaluation/Lfm3/Reference/tokenizer.py \
  --run Local_Data/Audio_Timing/Liquid/Lfm3_Audio/same_clip_reference_fp32_20261028
```

That inspection is already retained under `Analysis/Tokenizer/`; use its files rather than repeat it. The loaded tokenizer backend is exactly the upstream JSON, and both reproduce all 255 retained input IDs. The suggested patch changes the trained pre-tokenizer but produces **identical IDs for this actual prompt**. Returned IDs preserve the exact prompt and decode byte-identically to the retained transcript. The warning therefore does not explain this result or justify another inference. The inspection preserves the library source, both backend representations, raw logs and checksums; the pretrained files are untouched.

Other retained warnings concern greedy decoding ignoring temperature/top-k, the processor's legacy keyword route, and the upstream correct-but-slower PyTorch causal-convolution reference kernel because its optional optimized extension is absent. There was no model/device/precision substitution. These warnings and the exact processed inputs are retained for any later parity investigation.

`report.py --run RUN --name NEW_ANALYSIS --proof NEW_PROOF` regenerates only the offline numerical comparison; the final native report is `Analysis/comparison_v2.json`. Earlier analysis/proof drafts also remain private. Original recording, analysis WAV, Arabic and all model files were reverified unchanged. No Cloudflare call, emulator, app change, adapter training or automated test suite was run.

**Decision from this control:** higher precision and the native text-only path did not improve this sample. Retain LFM3 as an investigated alternative, keep the saved Whisper result as the stronger current rough-anchor baseline, and require a separately scoped alignment evaluation plus manual review before adopting any timings. One short clip does not establish general Arabic quality, long-recording behaviour or the cause of the remaining differences.
