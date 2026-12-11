# Full Al-Ma'idah pilot

**Owner request, 2026-10-27:** submit the roughly 70-minute recording as one input and assess **ayah-level** alignment. Manual review is mandatory before publication, including logged corrections. Word-level highlighting remains optional. The completed [window experiments](maidah_Window_Pilot.md) retain their own evidence; this experiment does not overwrite them.

## Preflight contract

Use the same manifest-verified, read-only Raad Al-Kurdi surah 5 MP3 and unchanged Tanzil Arabic as the window experiments. The original MP3 is 67,164,895 bytes and 4196.336313 seconds. Send its original encoded bytes through the documented JSON/base64 Turbo input, avoiding a much larger whole-surah WAV. Stream the request body to keep local memory bounded; its expected wire size is about 89.6 MB.

One explicit synchronous request is authorized for this test, with a client timeout capped at 900 seconds, bounded response, no redirects and no automatic retry. The estimated model cost is about $0.036 before free allowance, not an inspected invoice or quota balance. Cloudflare's [async batch documentation](https://developers.cloudflare.com/workers-ai/features/batch-api/) requires a total payload below 10 MB, so that path does not fit this original MP3. The selected model's public schema does not establish that a 70-minute synchronous request will be accepted; size/time rejection is an experiment result to preserve, not a reason to claim success or silently substitute an input.

Keep the short/window input limits intact. A separate `Timing/Evaluation/Full/` entry point explicitly caps this experiment at a 72,000,000-byte original, 4500 seconds, a wire payload below 100,000,000 bytes and the existing owner-selected Turbo settings. A default preflight performs no upload and creates no result directory.

## Alignment and review

Compare the returned observations against the unchanged imported Arabic using exact, source-order phrase anchors. At full-surah scale, use bounded-memory phrase indexing/ordered chaining instead of a quadratic all-word distance matrix. Recognition differences do not rewrite the source, and an unidentified start/end remains unresolved rather than being borrowed from a later word or interpolated.

Group evidence by ayah. Published intervals are an external comparison for this exact recording, not inputs used to manufacture the generated boundaries. Store safe numeric request metadata, validation diagnostics, phrase/source identities, candidate ayah endpoints and a review queue for all 120 ayahs. Committed proof contains references/numbers only; recognized words and the complete untrusted service response must be retained privately under the [mandatory retention contract](../../Setup/Cloudflare/retention.md#persistent-paid-response-cache-and-original-inputs). Credentials are never retained in response artifacts.

Every ayah starts **unreviewed**. Before publication a reviewer must listen against the original text, check introductions, transitions, pauses, repetitions, clip edges and missing passages, and record approved/corrected times, reason, reviewer/date and exact recording identity. Automated agreement does not count as manual approval. No unreviewed timing file is served to app users.

The [Cloudflare workflow](../../Setup/Cloudflare/linker_Cloudflare.md) owns Fnox/account handling. The [Listening backlog](../../Descr/Features/Open/listening.md) owns adoption and our future reviewed-timestamp hosting; the Arabic itself remains unchanged.

## Completed full request

**2026-10-27:** the single original-MP3 request succeeded. Cloudflare reported the full **4196.3363125 seconds**, Arabic, and 285 segments. The request took **272.904 seconds**, returned **2922 word observations**, and all numeric word bounds passed strict validation. No automatic retry or paid-plan change was made. The estimated pre-allowance model cost remains **$0.03587867547615**, not a checked invoice.

Unique exact three-word phrases identified **117 of 120 ayahs**; ayahs **10, 30 and 86** have no retained phrase evidence. There are **1902** ordered phrase anchors; four conflicting candidates were explicitly excluded by the ordering step. Only **62/120** ayahs have both direct start and end candidates. There are 80 starts and 87 ends individually; unresolved boundaries remain blank.

Against the separately attached publisher intervals, available starts have median absolute disagreement **0.50 seconds**, maximum **4.60 seconds**. Ends have median **0.56 seconds**, maximum **22.26 seconds**. These are comparison disagreements, not listening-certified errors: repetitions and boundary conventions still need review. **None of the 120 ayahs is manually approved.** The full call establishes feasibility of processing the recording, not readiness to publish a timing file.

## Retention and exact limitation

The owner requested persistent output storage while this full request was already in flight. That receiver was written under the earlier numeric-only policy. It retained **all numeric timing observations, model metadata, source phrase references and the 120-ayah review queue**, but **did not retain the raw transcript/recognized word strings**. At the original stop boundary, the direction was to preserve/reuse that run without another request. This limitation is recorded explicitly in the cache's response status.

**Owner clarification and correction, 2026-10-28:** that numeric-only storage decision was wrong. Retaining the complete machine response separately from the unchanged source is mandatory for future calls. The existing audio/Arabic and candidates still support manual review, but the lost recognized words cannot be reconstructed from the timing numbers. No second full request has been made or authorized by this documentation update.

**Owner recovery direction, 2026-10-29:** the owner asked why not rerun to obtain the words and reaffirmed the Al-Kurdi reciter. This authorizes one explicit fresh full request of the same **Raad Al-Kurdi** recording to simplify alignment/review. Preserve the old entry and create a separate, deterministic recovery entry linked to it; an already attempted recovery must not run again automatically. Retain complete raw bytes/recognized strings before analysis. The current model page still lists $0.000513 per audio minute (checked 2026-10-29), about $0.03588 for this recording before allowance, not an inspected bill. Manual boundary review remains mandatory. This later instruction supersedes the earlier no-resubmission restriction for this one recovery.

**Recovery result, 2026-10-29:** the fresh full request reached HTTP **504**, after 320.46 seconds. Its complete 111-byte service-error response and SHA-256/HTTP receipt are retained below `Local_Data/Audio_Timing/Cloudflare/Whisper_Turbo/d6b670492418f44d07212e7a1f26a64eae8b48945d60c182a25ae2c3be03cd18/Response/`; persistent `Analysis/failure.json` records possible consumed usage and no automatic retry. It supplied no recognized words. This response did not report quota exhaustion; actual daily analytics is separately unavailable under the token's permissions. The old successful numeric run is intact.

The owner's subsequent direction is to finish transcription and agent review, then prepare hosting/mobile listening. Continue with bounded original-clock windows (at most 300 seconds each, small overlap, explicit join review), preserving this failed attempt. A clipped-input job is separate from retrying or deleting the full-request cache. Every new window must retain its raw output before analysis and stop on a failed/ambiguous response. Agent text/alignment inspection is recorded separately from actual listening approval.

The actual retained run is under `Local_Data/Audio_Timing/Cloudflare/Whisper_Turbo/2a90c3ce22d81a77699bda8ed775949cf5a0689fd25e5477e950fb70d847020e/`. `Request/` holds the exact request/provenance and vault references; `Analysis/` holds `response_info.json`, `timing_audit.json`, `ayah_review.json` and the finished retention receipt; `Reviews/` is reserved for explicit manual decisions. `Response/retention_status.json` says that raw transcript data is absent.

Byte-identical, checksum-verified, read-only copies of the **original 67,164,895-byte MP3**, **781,176-byte imported Arabic source**, and **30,296-byte published timings** are pinned once under `Local_Data/Audio_Timing/Originals/{Audio,Arabic,Published_Timings}/<sha256>/`. Manual review can use those originals even if a disposable WAV or Scratch result is removed. The private root is mode `0700`; these files are outside Git, app resources and the canonical asset manifests. No Quran text was changed or reformatted.

The [persistent cache workflow](../../Setup/Cloudflare/linker_Cloudflare.md) now provides raw-response capture before parsing for subsequent full/short calls, including HTTP errors and marked partial responses. A repeated input/model/settings fingerprint is refused before another upload. At the owner's original stop boundary, this path had only compiled. **Update 2026-10-28:** the later authorized [six-reciter cohort](broader_Turbo_Pilot.md) live-verified the shared short receiver, including complete raw retention after a real timing-validation failure. Existing full-recording results can still be analysed offline, but that later success cannot recover this legacy run's missing transcript. The full recording was not submitted again.

**Review implementation, 2026-10-29:** the [reviewed ayah timing workflow](../../Setup/reviewed_Ayah_Timing.md) now owns the runnable local player, exact source display, original-clock auditioning, durable review journal and gated native-format export. `just timing-review` opens this exact retained recording without another inference. Publisher times are explicitly labelled locating references; missing Whisper endpoints remain empty. **0/120 actual listening approvals** remain, and no replacement timing pack has been published or selected by the app.

## Completed window recovery

**Verified 2026-10-29:** all **15** bounded original-clock requests succeeded. The windows own contiguous 298-second cores, retain one second of neighbouring context where available, and never exceed 300 seconds. The total submitted audio was 4224.3363125 seconds, including 28 seconds of overlap. All **371,256 raw response bytes** remain in their individual immutable cache entries; the parent response index verifies those child sizes/hashes. Merging uses each observation's midpoint inside its ownership core, retains every discarded overlap in the original responses, and requires explicit listening review at all 14 joins.

The active parent cache is `Local_Data/Audio_Timing/Cloudflare/Whisper_Turbo/b3d85260d72d001409732f2342e70e7432eb8e781cb71b9e0a7b5e51e4d4bd72/`; its response-index SHA-256 is `1d9f11648ba11b8b66f0f6f74fc4909ebe05dce6cdfe5cb9fa0964c000d144c0`. It contains **2928 merged observations**, exact phrase evidence for **115/120 ayahs**, and both strict phrase endpoints for **59/120**. These counts describe this new result, separately from the legacy full result above.

Agent text inspection read all **120 source/model rows** and **121 strict difference groups**. Strict ordered matching found **2652/2841** exact source tokens; a separately labelled diagnostic omitting combining marks from an ASR-only view found **2696/2841**. Original Arabic and raw recognition strings remain unchanged. Eight explicitly explained contextual mappings supplement missing endpoint identities. The resulting **118 complete draft intervals** are unapproved; ayahs **1 and 65** retain unresolved starts. No neighbouring endpoint is borrowed or interpolated. Private decisions, input hashes and the report are retained under `Reviews/Agent_Text/`.

Inspection found unrelated opening/trailing recognition, spelling/split-word errors and possible repeated passages requiring hearing. The exact decoded PCM at 4191–4195 seconds has zero amplitude, despite trailing machine words. This is a demonstrable recognition artifact, not evidence that the original contains those words. No actual listening approval was recorded. [Text-free numeric proof](Reference/Chunked_Maidah_20261029/report.json).

`Code/Development/Assets/Timing/Evaluation/Full/Chunks/` owns preparation, bounded sequential execution, retained-child verification and offline merging. The frozen plan pins inputs/helper hashes, caps the job at 16 calls/4500 submitted seconds, reuses complete verified successes, and stops on existing failed/partial entries. No new inference is needed; the reusable offline commands are:

```sh
just cloudflare-chunks-plan Local_Data/Audio_Timing/Experiments/Maidah_Chunks_20261029/plan.json
just cloudflare-chunks-merge Local_Data/Audio_Timing/Experiments/Maidah_Chunks_20261029/plan.json
just timing-review
```

**Resume:** use the active word-retaining player for actual listening of the opening, unresolved starts, window joins, repetitions and all 120 ayah intervals. Keep private agent text inspection and actual listening approval separate. A protected owner phone preview may expose explicitly labelled drafts for evaluation; approved app timing publication and native catalogue adoption still require the complete listening journal. No replacement pack is approved. Return to multi-reciter evaluation only after this pass.
