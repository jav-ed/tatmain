# Local LFM3 speech synthesis

**Completed 2026-10-28:** generated one short ordinary-text sample in Arabic, German and English, with every returned output retained and playable WAVs ready for the owner. The native local path works on javPc; pronunciation and naturalness remain pending listening review. This is separate from Quran text, recitation and the app's design.

## Scope and ownership

Use the [official TTS example](https://huggingface.co/LiquidAI/LFM3-Audio-2B#speech-synthesis-tts) with the same pinned original weights and isolated CPU runtime already checked in the [LFM3 reference comparison](Audio_Timing/liquid_Lfm3.md). That page owns the model/runtime acquisition, exact revision and research licence; this page owns the speech-generation workflow and observations. The pinned LFM Open License permits this private noncommercial research use. No model redistribution, public deployment or use of a person's cloned voice is selected.

Add `Code/Development/Speech/Lfm3/` for the three ordinary input texts, one local generation command and one bounded worker. Keep durable private runs below `Local_Data/Speech/Lfm3/<run-id>/`, with `Request/`, `Response/`, `Analysis/` and `Reviews/`. Reuse the existing raw-output capture and model verification instead of moving the timing pipeline or copying weights. No canonical Quran/translation file is read or modified.

Use the documented full processor/template and an assistant audio-start prefill. Select the generic male voice in Arabic, German and American English; preserve the authored input strings exactly. Keep upstream audio sampling settings, explicit CPU float32/eager execution, fixed seeds and bounded generation. Retain all returned token/audio-code fields before codec decoding, then the decoded waveform and playable WAV without trimming or normalization. Failed or partial output stays available and never triggers an automatic retry.

## Commands and retained evidence

The [authored samples](../../../Code/Development/Speech/Lfm3/samples.json) contain one short greeting and sentences about a pleasant day and a walk in a park in each language. These are ordinary evaluation sentences, not Quran text, translations, recitation, a cloned voice or app content. Use the fixed set for this bounded pilot.

```sh
uv run Code/Development/Speech/Lfm3/generate.py --run-id NEW_SPEECH_BATCH
```

Without `--execute`, this verifies the pinned model and preflights inputs, runtime lock and available RAM. Append `--execute` for an authorized local generation. It prepares the existing exact CPU environment, launches its Python directly under the shared RSS/wall watchdog, and loads the model once for the three sequential languages. A run ID is single-use. Retained output takes priority over rerunning generation.

The CPU float32/eager worker uses four threads, seed 0 per language and at most 256 generation slots per sample (speech frames count as slots). Native audio sampling is temperature 1.0, top-k 128, repetition penalty 1.1 and window 4096; text sampling is greedy with penalty 1.0. Startup requires 16 GiB available RAM; the worker is bounded to sampled 14 GiB RSS and 900 seconds for the complete batch. No external inference service is called and no new model or dependency is installed.

`Request/` holds the exact ordinary inputs, rendered conversations/tensors, worker/launcher snapshots, checked model definition and loaded configuration, and the isolated runtime specification/lock/versions. `Response/<Language>/` holds every returned generation field before decoding, the full special-token sequence view, every codec-returned field, the exact float32 `waveform.wav`, a PCM16 `sample.wav` for listening, and numeric measurements. Nothing is trimmed, denoised or amplified; an out-of-range waveform cannot be silently clipped into a listening copy. The float WAV is decoded again and must reproduce every returned sample exactly.

Raw stdout/stderr and fsynced stage events are also retained. The shared capture receipt hashes all response files recursively, including each language folder. `Analysis/integrity.json` records the final input/model/output checks. `Reviews/` is reserved for actual listening feedback; a successful WAV export is not a pronunciation or naturalness approval.

## Results, 2026-10-28

The retained batch is `Local_Data/Speech/Lfm3/ordinary_ar_de_en_20261028/`. It completed all three generations in **151.131433763 seconds** including startup, weight loading and codec decoding. Peak completed-child RSS was **12,315,717,632 bytes (11.470 GiB)**; the one-second samples peaked at 10,387,021,824 bytes and missed the short loading peak. These are local CPU measurements, not mobile or GPU performance claims.

| Sample | Audio duration | Audio frames | Generation time | Codec time | Peak amplitude |
| --- | --- | --- | --- | --- | --- |
| Arabic | 7.20 s | 90 | 44.536 s | 3.850 s | 0.6851 |
| German | 7.84 s | 98 | 47.590 s | 2.881 s | 0.4237 |
| American English | 6.96 s | 87 | 35.530 s | 2.578 s | 0.4796 |

Each waveform is mono 24 kHz. Every generation ended on configured EOS ID 124900, well below its 256-slot cap; the returned audio is nonempty and finite, and each float WAV exactly reproduces the codec output. Listening copies use PCM16 without trimming, denoising or gain adjustment. The unchanged authored input strings, original model files and all response checksums passed verification. The expected speech content still needs a listener to compare it with the supplied text; an end marker does not prove that all words were spoken correctly.

The generic upstream tokenizer warning is retained. The loaded upstream tokenizer has not been replaced or patched; the reference investigation owns the earlier heuristic inspection. Greedy text decoding also logs that temperature/top-k text flags are inapplicable; the separately selected audio sampling settings remain explicit. No crash, cap, memory stop, automatic retry, GPU change, external inference request, app change or automated test suite occurred.

The samples are presented in the owner's chat and listed under [To hear](../../Live_Working/Owner_Checks/to_Hear.md). That review asks whether each reads the ordinary input completely, clearly and naturally, and whether there are pronunciation mistakes, odd pauses, abrupt endings or audio glitches. No subjective quality score or app adoption is claimed before listening.

**Current verdict:** keep this as a reproducible local speech-synthesis candidate pending the owner's review. The weaker earlier ASR result does not establish TTS quality, and three short samples do not establish long-form performance or support for every accent.

## Quantized comparison

**Authorized 2026-10-28:** the owner heard the original samples and said they work well, then requested the quantized model with the exact same three ordinary texts, a quality/speed/RAM comparison, complete retained output and both versions playable in chat. Keep the saved float32 outputs as the baseline instead of generating them again.

**Cancelled by the owner, 2026-10-28:** native TTS capability/source inspection finished, but no quantized speech generation started. The owner requested removal of the local downloads and a return to Cloudflare. Do not resume or reacquire the local model on the strength of the earlier authorization.

Add `Speech/Lfm3/Quantized/` for the native llama.cpp TTS command and its acquisition/capability checks; keep shared input texts in their existing manifest. Reuse the already checked Q4_K_M weights, Q8 audio projector, licence and native runtime from the [local model investigation](Audio_Timing/liquid_Lfm3.md). Both sides use CPU execution, four threads and the generic male voice. Match the documented language/prompt/sampling controls where supported, record any runtime or initialization differences, and distinguish whole-run resource costs from speech-generation time. This measures two practical runtime/model configurations rather than isolating quantization alone.

Retain the native request, full stdout/stderr, all exposed generated outputs, unchanged baseline identities and WAV measurements under a new private speech run. Do not trim or normalize either side. The current native CLI's capabilities and stop conditions must be checked before inference; unsupported settings cause a descriptive failure rather than silent substitution. Quality comparison needs paired listening and does not inherit a score from the earlier recognition experiment.

## Owner-requested removal

**Completed 2026-10-28:** `uv run Code/Development/Speech/Lfm3/cleanup.py --execute` removed the original-weight and GGUF model downloads/native runtime, the isolated reference environment, private Hugging Face runtime cache, and the two clean source clones. Shared Python/package caches were preserved. This freed **5,851,750,400 observed filesystem bytes (about 5.45 GiB)**. No local model process was active.

The removal receipt is `Local_Data/Speech/Lfm3/Audits/removal_20261028/result.json`; acquisition identities/licences/transfer receipts were saved beside it before deletion. **180 protected evidence files** passed before/after byte-count and SHA-256 comparison, including generated speech, ASR outputs, Cloudflare results and original review inputs. Code, input texts, findings and playable samples remain available. The cleanup command is explicit and single-use; it never prunes shared caches or removes the original recordings/Arabic.
