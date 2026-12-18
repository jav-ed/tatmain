# Whisper turbo requests

**Current Al-Ma'idah result, 2026-10-29:** the full-request recovery timed out at the service with HTTP 504. A separate bounded job completed all 15 original-clock windows and retained every raw response. No more inference is needed for this recording. [Result and review scope](../../Investigation/Audio_Timing/full_Maidah_Pilot.md#completed-window-recovery).

**Verified 2026-10-27; raw retention live-verified 2026-10-28:** the development machine can call Workers AI directly with the owner's API token. The resumed six-reciter cohort retained complete raw responses and recognized words for all 18 requests, including one rejected timing result. We keep this working integration for bounded experiments. Word-timing quality remains under investigation; nothing here enables model-generated timings in the app. The [Turbo pilot](../../Investigation/Audio_Timing/cloudflare_Turbo.md) and [broader cohort](../../Investigation/Audio_Timing/broader_Turbo_Pilot.md) own the results, and [Audio timing](../../Investigation/Audio_Timing/linker_Audio_Timing.md) owns wider alignment research.

## Model and request contract

The owner selected [`@cf/openai/whisper-large-v3-turbo`](https://developers.cloudflare.com/workers-ai/models/whisper-large-v3-turbo/) on 2026-10-27. Do not silently fall back to the older Whisper model. Turbo's [input schema](https://developers.cloudflare.com/workers-ai/models/whisper-large-v3-turbo/schema-input.json) accepts JSON/base64 audio; its [output schema](https://developers.cloudflare.com/workers-ai/models/whisper-large-v3-turbo/schema-output.json) places individual word times under `segments[].words[]`.

The script sends `task=transcribe`, `language=ar`, `vad_filter=false`, `condition_on_previous_text=false`, and `beam_size=5`; other controls retain the documented hosted defaults. No Quran text is sent as `initial_prompt` or `prefix`. Compare the unconditioned observations locally against the unchanged imported text. VAD, manual seeking and silence removal are disabled so the analysis copy retains its decoded playback clock.

Credentials are injected only into the child process. The authenticated request goes to Cloudflare's account-scoped HTTPS inference endpoint, has a 60-second timeout and a 4 MiB response bound, and refuses redirects and automatic retries. The pilot accepts a separate regular mono 16 kHz signed 16-bit PCM WAV, at most 30 seconds and 2 MiB. Original audio and Arabic remain read-only and must match the committed manifests. [Quran text boundary](../../Decisions/quran_Text_Boundary.md).

## Run a bounded experiment

From the app repository, choose **new** output folders. The example uses our existing, permitted Raad Al-Kurdi recording and published ayah times; MP3Quran's rights review (Quran_Resources, `Project_Manag/Docs/External/Providers/Recitations/mp3quran_Net.md`) owns permission. This performs no source download or asset adoption:

```sh
uv run Code/Development/Assets/Timing/prepare.py \
  --recording Audio/MP3Quran/raad-kurdi-r1/112.mp3 \
  --timings Audio/MP3Quran/raad-kurdi-r1-timings/112.json \
  --reference Text/Tanzil/quran-simple-clean.txt \
  --surah 112 --out Scratch/Audit/Timing_New/input
```

Preparation verifies manifests, decodes the complete short recording through FFmpeg, and writes `clip.wav` plus `provenance.json`. The receipt records original identities, exact WAV frames/hash, zero original offset and byte spans into the unchanged Arabic source; it contains no ayah text. Longer recordings need a separately designed and reviewed whole-word clipping workflow.

The next command is **offline preflight**. It checks the WAV, source receipt, bounds and output location; it prints the plan and leaves the proposed result folder absent:

```sh
uv run Code/Development/Assets/Timing/cloudflare.py \
  --audio Scratch/Audit/Timing_New/input/clip.wav \
  --input-receipt Scratch/Audit/Timing_New/input/provenance.json \
  --rights-reference https://www.mp3quran.net/eng/privacy \
  --out Scratch/Audit/Timing_New/turbo
```

To upload exactly that clip, prefix the same command with `fnox exec -c "$HOME/.config/fnox/cloudflare-ai.toml" --` and append `--execute`. That explicit flag consumes inference quota. The script reads injected variables itself, so there is no shell expansion of the token. No billable plan upgrade or bulk job is part of this workflow.

Execution must preserve the complete raw service response privately before deriving a safe request receipt, numeric observations and, with `--input-receipt`, a numeric reference comparison. Follow the [mandatory retention contract](retention.md#persistent-paid-response-cache-and-original-inputs); numeric outputs alone are insufficient. An interrupted/invalid run is not retried automatically; its request may already have consumed quota. Inspect the error/usage before deciding on another call. A request receipt alone does not prove successful inference or complete response retention. Missing, malformed or out-of-range word times stop the run; phrase times cannot stand in for words.

Review without another API call:

```sh
uv run Code/Development/Assets/Timing/review.py \
  --input-receipt Scratch/Audit/Timing_New/input/provenance.json \
  --candidate Scratch/Audit/Timing_New/turbo/candidate.json \
  --comparison Scratch/Audit/Timing_New/turbo/comparison.json \
  --out Scratch/Audit/Timing_New/turbo/review.json
```

All outputs remain unreviewed candidates. The comparison extracts delimiter whitespace from **model units only**, then requires exact Unicode equality in source order. It neither normalizes nor rewrites the imported Arabic. Repeated-word ambiguity and unmatched words remain unresolved. Raw codepoint edit distances are numeric diagnostics, never repairs or invented timings. The owner's current target is ayah-level following; word accuracy is optional. Manual audio/text/boundary review and logged corrections are mandatory before publication. Derived committed proof contains no transcript; owner-authorized raw service output is retained privately as described below and never becomes Quran source.

The [reviewed ayah timing workflow](../reviewed_Ayah_Timing.md) owns the actual listening/approval process, local Al-Ma'idah review player, resumable private journal, guarded export and later hosting/native adoption. `just timing-review` uses retained originals and makes no Cloudflare request. Numeric analysis above does not replace this manual gate.

## Code and evidence ownership

`Code/Development/Assets/Timing/` stays one cohesive folder: `prepare.py` owns analysis copies; `reference.py` verifies originals and source spans; `audio.py` bounds WAV input; `cloudflare.py` owns the request; `result.py` validates numeric observations; `compare.py` checks source-order/ambiguity; `review.py` compares coarse ayah intervals. No file or symbol move was needed in this code subtree.

Scratch is disposable. Keep durable, text-free numerical evidence and conclusions under the owning [investigation](../../Investigation/Audio_Timing/cloudflare_Turbo.md); never commit credentials, a model transcript or an unreviewed app timing import. A shelved method stays in that topic folder with its reason. A proven production alignment method needs its own decision and acceptance evidence before catalogue use.

## Longer original-clock windows

For a whole long recording, `Evaluation/Full/Chunks/` now freezes a complete job with immutable source/helper hashes, <=300-second windows, explicit overlap/core offsets, <=16 calls and <=4500 submitted seconds. Preparation and plan verification are offline. An execution stage accepts an explicit maximum of one or sixteen **new** calls, reuses verified successes, stops on failure/partial evidence and has no automatic retry. The clip receiver has a 180-second timeout and 4 MiB response bound. Merging is offline and refuses a missing/invalid child. Midpoint ownership avoids duplicated overlap observations without deleting raw evidence; all joins still require listening review.

```sh
just cloudflare-chunks-prepare Local_Data/Audio_Timing/Experiments/New_Job 36   # out folder, surah, optional reciter (default raad-kurdi-r1)
just cloudflare-chunks-plan Local_Data/Audio_Timing/Experiments/New_Job/plan.json
# Explicit inference, only for a newly authorized job:
just cloudflare-chunks-run Local_Data/Audio_Timing/Experiments/New_Job/plan.json 1
just cloudflare-chunks-run Local_Data/Audio_Timing/Experiments/New_Job/plan.json 16
just cloudflare-chunks-merge Local_Data/Audio_Timing/Experiments/New_Job/plan.json
```

`Chunks/prepare.py` owns exact PCM frames; `run.py` owns bounded sequential calls; `evidence.py` verifies children and clock ownership; `merge.py` owns derived numeric candidates and the immutable response index; `score.py --plan` compares those candidates with the provider's published times offline (a gap is a pointer for listening, never proof, since the published times have their own errors). This is separate from retrying the failed full request. Never change settings or delete cache entries merely to defeat duplicate protection.

**Rules learned on the second surah (verified 2026-10-29, Ya-Sin, [run page](../../Investigation/Audio_Timing/full_Yasin_Run.md)):**

- *New inference runs the helpers that froze its plan.* `run.py --execute` refuses when a helper file differs from the hash in the plan (`Frozen chunk helper changed`). Planning, verification and merging of a finished job stay possible after helpers were generalised and print `helpers_changed_since_plan`, so a drifted job is reported, never hidden. A changed helper therefore means a new plan, not a patched old one.
- *Timing validation is scoped to the window's ownership core.* A window starts one second of context before its core, and Whisper can put a zero-length word on the very first sample of a clip. Strict validation of the whole clip stopped window 3 of Ya-Sin on exactly that word, although its response was complete. `result.owned_word_times` now validates every word whose midpoint is in the core strictly (positive length, ordered, inside the clip) and only lists context words that fail; any other context irregularity still fails. The check lives in `Analysis/core_audit.json` of each child, and the raw response is untouched.
- *Silence is not safe.* Whisper turned the digital silence at the end of Ya-Sin into three words of subtitle-credit text (724.6 to 728.1 s). They stay in the raw response and never reach an ayah draft; check the last seconds of every recording with `ffmpeg -af silencedetect=noise=-60dB:d=2`.
- *The budget (<=16 calls, <=4500 s) is per job.* It fits one surah; the whole Quran for one reciter needs a deliberate, owner-approved higher bound and a per-surah loop, not an edit of these limits to pass a check.

The default remains the short-input guard above. The owner's [Al-Ma'idah investigation](../../Investigation/Audio_Timing/maidah_Window_Pilot.md) separately authorizes one five-minute sample. `Evaluation/window.py` verifies a large original with streaming SHA-256, decodes exact sample bounds, and indexes only original source byte spans for the intersected ayat. Complete and partial edge ayat are recorded separately. Existing short-input receipt formats remain supported explicitly.

```sh
uv run Code/Development/Assets/Timing/Evaluation/window.py \
  --recording Audio/MP3Quran/raad-kurdi-r1/005.mp3 \
  --timings Audio/MP3Quran/raad-kurdi-r1-timings/005.json \
  --surah 5 --seconds 300 --out Scratch/Audit/Maidah_New/input
```

Use the normal Cloudflare command with this input receipt and explicit `--maximum-seconds 300 --comparison-mode anchors`. The increased guard is **300 seconds/10 MiB**, not an unlimited upload. Anchors mode deliberately omits the quadratic codepoint-distance matrix; it still performs exact source-order/ambiguity matching. A 180-second guard is also available. Only `--execute` sends audio.

The call saves a safe numeric `timing_audit.json` before strict timing validation. Invalid intervals remain quarantined, with an explicit failure and no validated candidate; their text comparison can still explain a failure without another inference. `response_info.json` retains only safe model metadata and latency. The complete raw response, including recognized words, must also remain in the private persistent cache under the retention contract below.

`Evaluation/acoustic.py` checks RMS/spectral features and word intervals; `Evaluation/report.py` combines those flags with complete/edge-ayah lexical counts and produces an entirely **unreviewed** numeric correction queue. They are offline analysis, not phonetic approval. Read the window investigation for the actual detector limitations, proof, script-managed NumPy/Matplotlib versions and any follow-up voice detector. Neither original audio nor Arabic is processed destructively.
