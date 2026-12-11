# Persistent paid-response cache and original inputs

**Complete window recovery, 2026-10-29:** the active Al-Ma'idah parent cache has a checksum-bound `Response/index.json` pointing to 15 complete child raw responses (371,256 bytes); it does not invent a combined service response. Original child strings, including discarded overlap observations, stay intact. `Analysis/` holds merge/source comparison packets, and `Reviews/Agent_Text/` holds explicit agent text decisions and draft mappings. Actual listening decisions remain in the separate listening journal. [Exact cache identity and findings](../../Investigation/Audio_Timing/full_Maidah_Pilot.md#completed-window-recovery).

**Owner direction, 2026-10-27, reaffirmed 2026-10-28:** preserve the output and original data for later manual review rather than consuming quota to obtain them again. **Whisper's recognized words and complete raw response are mandatory review evidence. Numeric timings and source matches do not replace them.** The cache is `Local_Data/Audio_Timing/`, explicitly ignored by Git, outside the app's resource inputs and independent of Scratch cleanup:

```text
Local_Data/Audio_Timing/
  Originals/
    Audio/<sha256>/005.mp3
    Arabic/<sha256>/quran-simple-clean.txt
    Published_Timings/<sha256>/005.json
    API_Inputs/<sha256>/clip.wav
  Cloudflare/Whisper_Turbo/<request-fingerprint>/
    Request/       request metadata and references into Originals
    Response/      untrusted raw bytes, checksum/completeness receipt or explicit legacy status
    Analysis/      machine timing observations and candidate ayah evidence
    Reviews/       reviewer/date, decisions and numeric corrections
```

For every new ASR request:

1. Save the complete, unmodified response bytes before JSON parsing, word extraction, whitespace handling, alignment or timing validation. Preserve every returned field, including recognized words, any segment/full transcript, word/segment timestamps, probabilities and model metadata. Missing fields must remain missing, never reconstructed or invented.
2. Keep that machine output as **untrusted ASR evidence**, separate from the authoritative imported Arabic. Preserving it does not approve its wording or permit replacing, correcting or normalizing Quran source text.
3. Retain a byte-count/SHA-256/completeness receipt, request model/settings and exact input identity/clock. Keep byte-identical original audio and Arabic available, plus the exact uploaded analysis clip when a clip was used. Analysis and reviewer/date/corrections belong in their separate folders.
4. Do not mark a run fully retained or ready for a complete transcript-based review until its raw response and receipt are verified. A write, parse or validation failure is an explicit failure; keep captured bytes, error bodies and marked partial responses. Do not erase the evidence or automatically pay for another request.
5. Reuse the saved response for subsequent analysis. No automatic expiry or cleanup may remove it; deletion needs an explicit owner decision after the reviewed output is secured. Committed numerical summaries and Scratch outputs are additional artifacts, never the only copy of model evidence.

`Timing/Archive/cache.py` owns snapshots, request identity, private raw capture and raw-cache loading. Originals are copied byte-for-byte, verified against their source identity, deduplicated by SHA-256 and kept read-only; the private root is mode `0700`. Raw responses use private files and fsync, with incomplete/error bodies explicitly marked. Request fingerprints include the actual input-audio hash, model and settings. Existing entries are refused **before** another upload; a failed/incomplete cache is never silently replaced by a new paid request. Credentials/request authorization headers are not stored.

The full and short execution paths now create the cache before inference and save service response bytes before JSON parsing. `cache.load(plan)` can reparse a complete checksum-verified raw response offline. Re-analysis must never replace a manual review record with fresh model guesses. **Before another billable full-recording request, verify that response capture preserves recognized strings and passes its receipt checks, including when downstream parsing or timing validation fails.** The shared short receiver passed this live gate on 2026-10-28: Alafasy 1:7 retained all 1,495 response bytes and nine original recognized word strings; the subsequent 18-input cohort retained 29,600 response bytes and 178 recognized units. Hudhaify 2:14 genuinely failed strict timing validation, while all 2,727 raw bytes and 19 recognized strings remained available. This proves that validation failure does not discard the response. It does not establish full-recording model quality or authorize repeating the previous full request.

**Current legacy limitation:** the full Al-Ma'idah call had already started under the numeric-only receiver when the owner requested raw retention. `Archive/retain.py --run PATH` preserved its complete numeric artifacts and pinned all originals without another API call. Raw recognized word/transcript strings from that one call are absent and its status file says so. The [full pilot](../../Investigation/Audio_Timing/full_Maidah_Pilot.md) owns its exact location, results and resume plan. At the owner's original stop boundary, new capture wiring had only compiled; the later authorized cohort now provides the short-request live proof above. It does not recover the legacy transcript.

**Correction, 2026-10-28:** discarding the recognized strings was the wrong storage decision. The Quran-preservation rule protects the original source; it does not require deleting separately labelled model evidence needed for review. The legacy numbers cannot recover the missing transcript. A new request would produce a new response, not retrieve that lost response. At that point no second full request had been made or authorized. The owner subsequently authorized one explicit recovery on 2026-10-29; the [full pilot](../../Investigation/Audio_Timing/full_Maidah_Pilot.md) owns its exact scope and result.

The full source test has a separate `Evaluation/Full/run.py` entry point. Its default is preflight only; `--execute` uses Fnox, the persistent-cache duplicate guard and the explicit full-input limits recorded in the pilot. It sends original MP3 bytes as a bounded streamed JSON/base64 request, and `Full/align.py` produces source-order phrase evidence and an unreviewed ayah queue without a full quadratic word matrix. It neither rewrites Arabic nor fills missing endpoints. The model's hosted weight revision remains unpinned.

The [cohort workflow](../../Investigation/Audio_Timing/broader_Turbo_Pilot.md#frozen-preparation-and-staged-execution) adds an explicit 45-second/2 MiB per-ayah input mode without changing the default short bound. It pins the exact input receipt and executed receiver/helper source before upload; derived numeric audits/comparisons/candidates are stored in each cache's `Analysis/` as well as Scratch. Its staged one-call gate and offline replay prevent unnecessary requests. Canonical text and raw responses remain unchanged during the separately labelled model-combining-mark diagnostic; it never replaces primary strict scores or approves timings.

## Explicit legacy transcript recovery

**Owner-authorized 2026-10-29:** one fresh full Raad Al-Kurdi Al-Ma'idah request may recover recognized words that the old receiver discarded. This is an explicit recovery, not an automatic retry. The [full pilot](../../Investigation/Audio_Timing/full_Maidah_Pilot.md) records authorization and the eventual result.

```sh
just cloudflare-maidah-plan Scratch/Audit/Timing_Maidah_Recovery_20261029
just cloudflare-maidah-recover Scratch/Audit/Timing_Maidah_Recovery_20261029
```

The first command verifies the exact source/manifests and legacy identity without creating an output folder or using the network. The second consumes one inference request. The full profile keeps the original 4500-second/72 MB audio and 100 MB wire bounds, 900-second timeout, no redirects/retries, unchanged model settings and no Quran prompt. It copies the executed receiver/helper sources into the request archive before upload.

`Archive/recovery.py` requires the old full request's matching audio/model/settings/reference/publisher identities, explicit missing-raw status and no captured raw/partial/receipt evidence. `recovery_of` contributes to a separate deterministic cache key. Existing normal cache keys stay unchanged. The old cache is never removed; any existing recovery entry refuses another upload. No delete, random suffix or model-setting change may bypass that guard.

After the request, the runner reopens the checksum-verified complete raw cache before deriving results. Numeric audits, response metadata, the 120-ayah candidate queue and any downstream failure are retained under its persistent `Analysis/` as well as Scratch. The new recognized words remain private machine evidence. They cannot alter the original Arabic or turn into listening approvals.
