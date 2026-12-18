# Broader Whisper turbo pilot

**Completed 2026-10-28:** the planned 18 clips across six reciters ran successfully as service requests, with complete raw response retention. Seventeen passed strict timing validation; one zero-duration interval was rejected without losing its recognized words. The unchanged source has 174 words, with 154 primary exact anchors and 170 in a separate diagnostic accounting only for ASR-added combining marks. These are lexical review aids, not word-error rates or phonetic approvals. The [first pilot](cloudflare_Turbo.md) and this cohort do not establish reviewed acoustic boundaries. The [Cloudflare workflow](../../Setup/Cloudflare/linker_Cloudflare.md) owns credentials and API settings.

**Owner order update, 2026-10-27:** first perform the [single-reciter five-minute Al-Ma'idah check](maidah_Window_Pilot.md), then return to this fixed cohort. That detour and the later full recording retain separate evidence; the owner resumed this cohort on 2026-10-28.

**Resumed by the owner, 2026-10-28:** after the local LFM3 detour, resume Whisper turbo ayah timing. The frozen 18-input plan totals **281.233625 audio seconds** and stays within the original 360-second bound. Its first fresh short call must prove complete raw word/segment retention before the remaining independently planned requests. Do not resubmit the legacy full-recording request to recover its missing text. Canonical Arabic stays unchanged and no candidate becomes app data without manual review.

## Fixed cohort and bounds

Use the already held Islamic Network 64 kbps per-ayah originals for `ar.alafasy`, `ar.husary`, `ar.abdurrahmaansudais`, `ar.ahmedajamy`, `ar.hudhaify` and `ar.shaatree`. Every input must match its committed hash and remain read-only. The provider review (Quran_Resources, `Project_Manag/Docs/External/Providers/Collections/islamic_Network.md`) permits the private educational/development use; this does not select commercial redistribution or own audio hosting. No new recordings or Quran text need to be downloaded.

Each reciter supplies the same three complete ayahs: **1:7**, **2:14** and **55:13**. The unchanged imported reference has respectively 9, 16 and 4 words. The first two contain repeated exact words; the third offers a short passage with extended recitation across the cohort. Local metadata shows whole-file durations from about 6 to 32 seconds. Keep every complete file, including the slower Husary 2:14 recording, rather than silently truncating it to the first pilot's 30-second bound.

Limit this cohort to **18 explicit calls, 45 seconds/2 MiB per WAV and 360 audio seconds in total**. Use the same owner-selected Turbo model/settings as the first pilot. There are no automatic retries, prompt-supplied Quran text, VAD, silence removal or shifted playback clocks. An unsuccessful sample remains an explicit failure; other independently planned samples may still run. Freeze source identities and decoded input receipts before making any calls.

Preflight also found that the held Ajmy **2:8** file has a 182.57-second container duration, unlike the other candidates for that reference. It is not in the fixed cohort and is not silently clipped or replaced; its cause is uninvestigated and must not be called an ASR failure. The 112:1 reference includes the source's opening, while short per-ayah recordings may omit it, so it is also excluded rather than counting an unverified text/audio scope difference as model error.

## What to measure

- Validate every returned word bound: finite, positive duration, original-clock range, order and overlaps. Keep invalid cases rejected, with safe numeric diagnostics rather than repaired times.
- Match against exact imported byte spans in source order. Report exact anchors, ambiguity, unmatched source words and surplus model units. Recognition differences never change the imported Arabic.
- Inspect the decoded waveform for leading/trailing activity and substantial low-energy pauses. Measure whether candidate words cover long quiet stretches or whether substantial activity lies outside the recognized span. An energy threshold is a diagnostic, not a verified phonetic word label.
- Look for permitted, independently labelled timings for the exact recordings. Compare them only if recording identity and annotation scope can be established. Agreement with another model or an unrelated take cannot be presented as ground truth.
- Keep numerical receipts and conclusions in committed proof, and the complete untrusted model response, including recognized words, in the private persistent cache under the [mandatory retention contract](../../Setup/Cloudflare/retention.md#persistent-paid-response-cache-and-original-inputs). Generated transcripts, audio payloads and credentials never enter committed proof; numeric summaries do not replace raw evidence. Preserve reviewed examples of both useful and failed cases, not just the best reciter.

## Acceptance and ownership

The pilot can establish whether Turbo is useful for candidate anchors and expose timing failure modes. Production word highlighting still needs reviewed word boundaries, recovery/rejection for unmatched or repeated speech, and recording-specific acceptance. Do not interpolate a missing word from its neighbours or treat a lexical match as acoustic approval.

If the approach is validated, the owner's direction is to serve **reviewed timestamp files through our own hosting**, identified by the exact recording hash and timing revision. The app can consume them offline alongside direct-provider audio. Provider/audio permissions remain separate; Caddy is the currently selected delivery adapter, not a permanent requirement.

Keep the existing seven shared helpers in `Code/Development/Assets/Timing/`. Put cohort planning, batch execution and acoustic/report tools together in a new `Timing/Evaluation/` subfolder so the parent stays small. The main documentation route remains [Audio timing](linker_Audio_Timing.md); [Listening A3](../../Descr/Features/Open/listening.md) remains the central feature record.

## Frozen preparation and staged execution

`Evaluation/Cohort/prepare.py --run-id NEW_ID` verifies and decodes exactly the 18 whole per-ayah originals, preserving source clocks and immutable Arabic byte-span references. It stores inputs and receipts persistently below `Local_Data/Audio_Timing/Experiments/Cohort/NEW_ID/`. No source content is downloaded or rewritten. The new explicit single-ayah receipt records that independent acoustic labels are absent; publisher timings from another recording are never substituted. The short input guard now admits an explicitly selected 45-second/2 MiB cohort limit while retaining the default 30-second guard.

```sh
uv run Code/Development/Assets/Timing/Evaluation/Cohort/run.py \
  --plan Local_Data/Audio_Timing/Experiments/Cohort/six_reciters_20261028/plan.json
```

This is offline preflight. Authorized execution prefixes the command with the explicit Fnox config, appends `--execute`, and defaults to **one** new request. The driver verifies the actual cached raw bytes, original recognized strings and receipt before recording that gate as passed. `--maximum-calls 18` then permits the remaining frozen inputs; completed result entries are checksum-verified and reused, while an existing incomplete paid cache is a hard stop rather than an automatic resubmission.

Each request pins the exact input receipt and executed receiver/helper source, then retains raw HTTP bytes before parsing. Numeric audits, response metadata, lexical comparisons and successful candidates are also copied into that request's persistent `Analysis/`; Scratch is only an additional disposable view. The driver keeps every real receiver stdout/stderr privately, records individual validation failures, and never calls them timing approvals. Full long-recording handling remains separate.

The model page was rechecked on 2026-10-28: $0.000513 per audio minute. This fixed cohort's estimated model cost is **$0.00240454749375 before free allowance**, not an invoice or inspected quota balance. [Cloudflare model pricing](https://developers.cloudflare.com/workers-ai/models/whisper-large-v3-turbo/). The [recording terms](https://alquran.cloud/terms-and-conditions) were rechecked the same day and still describe free noncommercial redistribution and personal/educational use; this experiment does not select public audio hosting.

## Results and replay

The frozen plan and results live under `Local_Data/Audio_Timing/Experiments/Cohort/six_reciters_20261028/`. All 18 requests completed once; the second stage reused the first completed result and made only the remaining 17 calls. **29,600 raw response bytes and all 178 recognized word units** are privately retained and checksum-verified, including full text, VTT, segment metadata and every other returned field. No raw transcript or Quran text enters the [committed numerical report](Reference/Cohort_20261028/report.json).

| Reciter | Strict exact anchors / 29 source words | Ayah identities supported for review | Direct start/end pairs |
| --- | --- | --- | --- |
| Alafasy | 29 | 3/3 | 3/3 |
| Husary | 13 | 2/3 | 2/3 |
| Sudais | 28 | 3/3 | 2/3 |
| Ahmed Al-Ajmy | 27 | 3/3 | 3/3 |
| Hudhaify | 28 | 3/3 | 1/3 |
| Shaatree | 29 | 3/3 | 3/3 |

The primary strict report has **154/174 unambiguous exact source anchors**, 17/18 structurally valid timing responses, 17/18 ayah identities supported by the documented review heuristic, and **14/18 direct boundary pairs**. A missing endpoint remains unresolved. Independent acoustic ground truth is absent; all manual approvals remain zero.

**Hudhaify 2:14:** the final extra observation has start=end=29.28 seconds in a 29.3094375-second recording. The receiver rejects this zero-duration interval and creates no validated candidate. Its 19 original recognized strings, metadata, complete 2,727-byte raw response, numeric audit and lexical comparison survived. No retry or silent repair occurred. This is the real downstream-failure retention check that the earlier raw-output mistake required.

**Husary 2:14:** Whisper returned 53 combining marks in its 17 word observations, whereas the exact imported simple-clean source has none. Thus the primary byte-preserving word comparison finds zero anchors for that case; this does not establish that the spoken words were all recognized incorrectly. `Cohort/orthography.py` separately compares a temporary view of **machine observations only** with its combining marks omitted. It never transforms the source, rewrites saved service output, removes other letters/punctuation, changes primary scores or creates timestamp candidates. That diagnostic identifies all 16 source words in order and brings cohort diagnostic anchors to **170/174**. Four source words remain unmatched even there. The complete raw responses remain available for manual inspection.

`Cohort/report.py --plan PLAN --proof NEW_FILE` runs only offline analysis, reusing the established 20 ms RMS/spectral diagnostics and persisting results, plots and flagged audio snippets in each cache's `Analysis/Acoustic/`. It flagged five observations across the cohort for listening; low energy alone does not establish a phonetic boundary. Per-ayah recordings explicitly lack publisher boundary comparisons. The private `Analysis/manual_review_queue.json` prioritizes unresolved endpoints, source mismatches and acoustic flags; the separate `Analysis/combining_mark_diagnostic.json` preserves the additional diagnostic.

**Verdict:** keep Turbo as a useful rough-anchor source across this bounded cohort, with complete replayable evidence. Review Husary 2:14's marked transcript and Hudhaify 2:14's rejected extra interval first, then the remaining unresolved boundaries. No new full-recording request, app timing import, publication or automated test suite occurred. All originals and canonical Arabic stayed unchanged. The earlier full Al-Ma'idah results remain unapproved and keep their explicit legacy missing-transcript limitation.
