# Reviewed ayah timing workflow

**Owner direction, 2026-10-29:** document the reusable audio-to-ayah workflow and get the Al-Ma'idah experiment running. The Quran and translations stay exactly as imported. The target is ayah-level following, seeking and repeat; word highlighting is optional. A model response is evidence for review, never approval.

## From a recording to a timing pack

1. **Rights and exact originals.** Record the permitted use, original audio size/SHA-256, unchanged Arabic source identity, surah and exact recording revision. Keep immutable originals available for review. A timing file belongs to one recording hash, not merely a reciter name.
2. **Bounded inference.** Reuse verified cached responses first. Any authorized new call has explicit duration/size/cost bounds and no automatic retry. Preserve the complete raw response, recognized words, segments and timestamps before parsing; numeric summaries never replace the raw evidence. [Cloudflare contract](Cloudflare/linker_Cloudflare.md).
3. **Candidate alignment.** Align machine observations to unchanged source identities/byte spans and group them by ayah. Preserve ambiguity, repetitions, rejected observations and missing endpoints. A separately labelled diagnostic may examine machine-added combining marks without changing source text or saved output; it does not approve timings. Never manufacture a missing boundary from its neighbour.
4. **Actual review.** Listen to the original recording while reading the imported ayah, check its beginning and end, introductions/opening, pauses and repetitions, and record explicit approval or unresolved status. Store reviewer, date, audio/source hashes, listened ranges, corrected times and reason. Saving a draft and exporting a model result do not count as listening review.
5. **Validated export.** Export only when every ayah has an explicit completed review and positive, ordered, non-overlapping bounds inside the exact original duration. Refuse missing reviews, changed source identities, stale edits, unconfirmed listening or invalid intervals. Keep the review journal and provenance separate from the public numeric file.
6. **Delivery and playback.** Publish the small reviewed numeric sidecar through our hosting with immutable size/hash/revision metadata. Audio can continue coming directly from its permitted provider. The app verifies the matching recording/timing identities and reads the sidecar offline; no AI runs on the reader's phone. Native acceptance and publication are separate from the review tool and remain gated by the completed pack.

## File ownership

`Code/Development/Assets/Timing/Review/` owns verified source loading (`source.py`), durable decisions (`state.py`), strict export (`export.py`), bounded waveform decoding (`waveform.py`) and the loopback server (`server.py`). Its `Web/` folder owns the focused browser player and review controls; `Verification/` owns checks against the running service and isolated browser workflow. Existing inference and acoustic tools stay in their current folders. Private review decisions stay under the selected run's `Reviews/`, outside disposable Scratch. Exported numeric files go into private `Local_Data/Audio_Timing/Reviewed/<recording-sha>/<revision>/` before any publication. No source asset folder is edited.

The internal review surface uses the established product language and a list plus focused editor: the reviewer finds one ayah, reads the original text, listens and adjusts boundaries, then records a decision. It does not redesign the app. A wide spreadsheet was rejected because source text and playback would lose focus; a single-card wizard was rejected because unresolved passages need direct navigation. Use the same layout at desktop width and a stacked equivalent on a phone. No new visual identity, model download or external font service is needed.

## Al-Ma'idah session

Use the retained Raad Al-Kurdi recording from the [full pilot](../Investigation/Audio_Timing/full_Maidah_Pilot.md): surah 5, 120 ayat, 4196.3363125 seconds, original MP3 SHA-256 `52f106b9090db0e3aaadcb0275e2ef25b1b66f2bb4c2b9c881823ac1c924a086`. The original Arabic is Tanzil simple-clean, SHA-256 `228df2a717671aeb9d2ff573002bd28d6b3f973f4bc7153554e3a81663d67610`.

**Current session, 2026-10-29:** the transcript was recovered through 15 original-clock windows after the full request returned HTTP 504; every raw response is retained and no further inference is needed. The cache, byte counts and inspection numbers are owned by the [full pilot](../Investigation/Audio_Timing/full_Maidah_Pilot.md#completed-window-recovery) and are not repeated here.

Agent inspection produced draft endpoints for **118/120 ayat**; starts **1 and 65 stay unresolved**. These are text/alignment decisions, **not listening approvals**. Source loading verifies the inspection inputs and includes their hashes in the review-session identity.

Published recording-matched intervals also exist for this particular example. They are an explicitly labelled locating/reference aid, separate from Whisper candidates and reviewer corrections. The app already permits this surah's publisher timing data. This task prepares an independently reviewed replacement and a reusable route for audio-only sources; it must not claim that copied publisher values are model-generated or manually reviewed.

The native [ayah timing parser](../../../shared/src/commonMain/kotlin/com/example/quran/core/audio/timing/AyahTimesParser.kt) accepts an ordered JSON list of `ayah`, `start_time` and `end_time`, with integer milliseconds and exactly the surah's ayah count. Keep that format for the reviewed export. The current native catalogue restricts remote timing URLs to MP3Quran, so selecting our own hosted replacement also needs an explicit trusted-catalogue integration after the pack is approved; a compatible JSON file alone does not deploy it.

**Verified 2026-10-29:** the review player, durable journal and guarded export are implemented. The real session remains **0/120 manually approved**. All candidate values stay in the review environment until actual review completes; publication cannot precede those decisions.

## Run and resume the listening review

Requirements are the retained private cache and immutable originals above, their canonical asset manifests, `uv`, FFmpeg/ffprobe and a browser. Reviewing needs no Fnox credential, Cloudflare request, model download, GPU or emulator.

```sh
just timing-review
```

Open [the local review player](http://127.0.0.1:18470/). With no argument it loads Al-Ma'idah. For any other surah add the retained Whisper request folder as the second argument: `just timing-review 18470 Local_Data/Audio_Timing/Cloudflare/Whisper_Turbo/<id>` (`timing-status`, `timing-export` and `timing-verify-server` take it the same way; verified 2026-10-29 on Ya-Sin, which shows its own title, ayah count and a separate journal). The server accepts only loopback connections. `just timing-review 18472` selects another port when needed; use the URL printed by that process. Keep the command running while reviewing; Ctrl-C stops it. Restarting the same verified session restores saved decisions and selects the first ayah still needing approval.

For each ayah:

1. Read the unchanged imported text. The browser verifies the complete Arabic file's SHA-256 and displays only its exact source byte slice using `textContent`. Expand **Whisper recognition for review** for the separately labelled original machine strings; clicking an observation auditions its returned interval. A displayed context window does not establish an ayah match.
2. The initial unapproved draft uses the retained **agent text mapping** when available, preserving missing endpoints. **Use inspected draft**, **Use Whisper draft** and **Use reference as draft** select explicit, recorded origins. **Play published reference** is a locating aid. Neither contextual mapping nor publisher agreement is listening approval.
3. Set the original-clock start/end in seconds, or seek and use the current position. **Play selection** auditions the chosen cut; **Play with 2 s context** includes nearby audio on both sides to catch clipped words, repetitions and an incorrect transition. The waveform is a visual aid, not a speech detector or an automatic correction. It decodes at most three minutes around the selected passage without changing the MP3.
4. Hear the complete ayah and both boundaries. For ayah 1, also **Hear the opening** and confirm its handling. The source's opening text stays intact; there is no retyping, splitting or replacement of Quran text.
5. Enter your name and a short note describing what you checked or corrected. Confirm actual listening, the exact spoken passage and the boundaries; ayah 1 has a fourth opening confirmation. Approve only when certain. Otherwise choose **Save draft** or **Mark unresolved** with a reason.
6. **Approve and next** saves an explicit decision and opens the next unfinished ayah. Navigation saves an edited draft before leaving. Before closing the tab, use **Save draft**; unsaved work triggers the browser's leave warning. Filters and the ayah selector allow revisiting gaps and unresolved passages.

Actual playback ranges are recorded separately from the checkboxes. Approval requires at least 95% measured coverage of the selected interval (and the pre-ayah opening for ayah 1), allowing small browser event gaps. Seeking does not count as hearing skipped audio. This is a workflow guard, **not proof of attentive human listening**: the reviewer must still hear the complete passage and make the explicit confirmations. No counter or checkbox auto-approves a row.

Every saved decision appends a private, fsynced `Reviews/<session-id>/events.jsonl` event with reviewer/UTC date, status, reason, draft origin, corrected milliseconds, confirmations, played ranges and audio/source hashes. The session identity also includes candidate and publisher-file hashes. Changed inputs produce another session; another tab's revision conflict produces a hard error requiring reload. A changed approved draft needs fresh approval. Reopening an approved row clears the visible checkboxes for any new review but retains its recorded approval until edited.

## Export and delivery gate

```sh
just timing-status
just timing-export
```

Status is read-only and makes no inference request. Export refuses incomplete or invalid reviews with a descriptive error. The UI export action applies the same contract. A successful export writes immutable `005.json`, `provenance.json` and private `reviews.json` below the recording hash and review-journal revision. The numeric file matches the existing native parser; provenance records its size/SHA-256 and the exact recording/source/session identities.

Keep the private journal and reviewer notes out of public hosting. After all 120 approvals, verify the numeric pack, prepare the hosting manifest and explicitly add the reviewed source to the trusted native catalogue. Check follow-along, seeking, repeat, offline retrieval and mismatched/corrupt-file rejection on the target app before claiming adoption. Existing publisher timing behavior remains available meanwhile. The local review server and original audio vault are **not** the production asset service.

## Repeatable verification and limits

Use an isolated server so verification drafts cannot become human approvals:

```sh
just timing-verify-server
just timing-verify
playwright-cli -s=maidah-review open http://127.0.0.1:18471/
playwright-cli -s=maidah-review run-code --filename Code/Development/Assets/Timing/Review/Verification/browser.js
playwright-cli -s=maidah-review run-code --filename Code/Development/Assets/Timing/Review/Verification/capture.js
```

The service checker accepts an explicit loopback URL; against the real session it performs read/negative-access checks only. Validation sessions use a separate journal and can never export. The browser check saves only labelled validation drafts, exercises real audio playback and verifies reload persistence, unchanged source byte slices and missing-boundary behavior. It never records a content approval.

**Verified 2026-10-29:** all 120 source/reference rows load, original audio byte-range seeking and bounded waveform decoding work, and the browser draft survives reload with playback evidence. In the active chunk session, missing strict-phrase endpoints remain empty (the browser check exercised ayat 2, 10 and 17); the agent text mapping separately leaves starts 1 and 65 empty. All 2928 machine strings remain available and the displayed sample matches its returned strings exactly. Wrong Host/cross-site requests, wrong write Origin, stale revision, missing confirmations, missing playback and premature export are refused. Desktop 1400 px and phone 375 px light/dark captures have no horizontal overflow; visual review rates this focused internal tool 8/10 and keeps the app's design unchanged. Captures stay in disposable `Scratch/Screenshots/Timing_Review_20261029/`; they are not timing evidence or required runtime inputs. [Original player verification](../Investigation/Audio_Timing/Reference/Review_Player_20261029/report.json), [current chunk and inspection proof](../Investigation/Audio_Timing/Reference/Chunked_Maidah_20261029/report.json).

Implementation gotchas corrected in the same change: the verification helper must not be named `http.py` because that shadows Python's standard library, and navigation must remain disabled while waveform loading/draft saving completes so the ayah selector cannot disagree with the displayed passage. Theme changes must redraw the canvas; captures use reduced motion and settled frames rather than an intermediate color transition. A quick browser state check or a Python compile alone would not have proved these workflows.

The initial player implementation made no API call; the later owner-authorized recovery above now supplies its retained words. No human approval, reviewed timing pack or native catalogue switch has been made. Actual listening of all 120 ayat remains the adoption gate. The first profile deliberately requires this exact retained Al-Ma'idah recording; another recording needs its own verified source profile and review session, not an override of these identities.

## Agent inspection and offline replay

`Review/Inspection/packet.py` prepares checksum-bound numeric comparison packets and can print bounded, exact source/model spans for inspection. `record.py` accepts explicit agent context decisions under `Reviews/Agent_Text/`, requires the full inspected scope, and writes draft mappings without touching the listening journal. `report.py` produces the text-free committed proof. No command below invokes Cloudflare:

```sh
uv run Code/Development/Assets/Timing/Review/Inspection/packet.py
uv run Code/Development/Assets/Timing/Review/Inspection/packet.py --from-ayah 1 --to-ayah 30
uv run Code/Development/Assets/Timing/Review/Inspection/packet.py --model-marks
```

The retained decision file binds the strict packet, diagnostic packet and raw response index. Replaying it requires that exact private path with `record.py --decisions PATH`; changed inputs hard-error. Text inspection flagged unrelated opening/trailing machine output, spelling/split-word errors and possible repetitions. The decoded original is digital silence at 4191–4195 seconds despite machine words there; that acoustic measurement does not establish hearing of the rest of the recording. Review all 14 window joins and both unresolved starts explicitly.

## Small owner listening packets

`Review/Listening/prepare.py` prepares one to four short reference cuts plus three seconds of context on each side, bounded to three minutes total context. It verifies the exact pinned original and source profile, decodes on the original playback clock, resamples to 16kHz mono PCM and cuts exact samples. Originals and Quran text are never changed. New private output belongs under the active cache's `Reviews/Owner_Listening/`; receipts bind recording/source/publisher hashes, original offsets, clip hashes and frames. Existing packets are never overwritten. No Cloudflare call or automatic approval is made.

**Prepared 2026-10-29:** `Starts_20261029` contains ayah1 at original23.740–47.280s (23.54s) and ayah65 at2380.120–2399.320s (19.20s), selected from the publisher's locating references because both agent starts remain unresolved. These are not claimed as model-generated endpoints. Context copies allow a later comparison without another inference request. Requests and replies belong in [To hear](../../Live_Working/Owner_Checks/to_Hear.md); record the scope of any owner feedback honestly, separately from approval of the entire surah or its opening.

**Owner feedback and hold, 2026-10-29:** the owner could not understand the requested judgment and reported that the two samples contain different reciters. The listening request is withdrawn and no approval is recorded. Both WAV receipts/hash/PCM formats verify, and each sample's PCM matches its exact interval in the retained full decode. The retained provider catalogue maps reciter221 to Raad Al Kurdi and the selected source URI; this is provider attribution, not independent identification of the speaker. Common original-file provenance cannot disprove mixed voices in that file or the owner's observation. Preserve the feedback in the packet's `owner_feedback.json` and resolve identity before another boundary request. The [speaker check](../Investigation/Audio_Timing/speaker_Consistency.md) measured where the recording changes sound. The agent can inspect files/text/alignment but must not imply it performed an acoustic listening review. A useful replacement presents **one** ayah's exact imported Arabic, original context and the same passage's proposed cut, asking specifically about omitted first/last words; unrelated passages without their text are not an adequate comparison.

```sh
uv run Code/Development/Assets/Timing/Review/Listening/prepare.py --ayahs 1 65 --out Local_Data/Audio_Timing/Cloudflare/Whisper_Turbo/CACHE_ID/Reviews/Owner_Listening/NEW_PACKET
```

## Phone preview

The read-only phone preview of the unapproved drafts is in [Phone preview of the timing drafts](protected_Phone_Preview.md). It runs on this machine; its page on g12 was removed on 2026-12-18.
