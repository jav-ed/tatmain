# Reciter catalogue verification

**Download integration verified on javPc, 2026-10-26; expansion paused by the owner, 2026-10-27.** The original nine voices retain their IDs and order. The [current catalogue](current_Catalogue.md) owns the selected voice count, recording identities and timing coverage; all selected voices have normal surah download paths, including Raad Al-Kurdi. The first four entered after checkpoint `0a8ebca`; later batches append after verified checkpoints. An API entry or complete unselected source record is never itself a playable app choice.

## Owner scope stop, 2026-10-27

The owner said the current number is enough and asked for other tasks. Selection stays at **100 reciters**; no further adoption is scheduled. The absent-timing verification worker was interrupted after Fouad Alkhamery's checkpoint reached **108/114 files**. Both owned worker processes exited. Its job state and any transfer cache remain available for an explicitly requested restart; owner interruption is not a rejected source or a completed recording.

Five further complete evidence records remain unselected: Alijon Qori (`10917`), Asim Al-Luhaidan (`10922`), Ayman Rushdi Swaid (`10925`), Bader Alturki (`254`) and Faisal Al-Hajry (`307`). They do not change app choices or package proof. The completed matched phase and its seven explicit rejections remain recorded below. Reopen the existing intake only when the owner asks; retain its strict source checks and deliberately adopt any future batch separately. This scope stop does not remove the listening, permission or platform limits of the selected catalogue.

## Intake and ownership

After checkpoint `06dae69`, four more complete absent-timing sets entered selection: Abdullah Alqarafi, Abdullah Kamel, Abdulrahman Alshahhat and Ahmed Al-Swailem. All 114 originals of each passed full decoding and exact byte/hash checks; they offer whole-surah playback without invented ayah times. This batch changes selected metadata only.

Saleh Al-Habdan, Saleh Alsahood, Saleh Alshamrani and Sayed Ahmad Hashemi append after the previous 80 identities, with **104, 113, 108 and 113** accepted timing lists respectively. Every set has 114 fully decoded/hashed originals; timing exceptions retain whole-surah playback without guessed follow-along. Sayed's fresh surah-1 preflight matched **652,642 original audio bytes / 1,596 timing bytes**. The singular exception notice now says “one surah”; its 375-point semantics passed in the maintained profile flow, with the existing headless glyph-rendering limit explicitly retained. A fresh **375-dp Android 14** capture of Nabil's profile on 2026-10-27 rendered its name, controls and complete singular exception text without that clipping; it was viewed before further interaction. The profile remains about 8/10, with no redesign or audible-playback claim.

```text
Code/Development/Assets/Reciters/
  inventory.py              # bounded public metadata snapshot, no Quran text
  candidates.py             # pinned eligibility, person deduplication and explicit timing phase
  Sources/20261026/          # exact metadata responses and URL/hash receipts
  verify.py                 # resumable complete-recording intake
  inspect_audio.py          # full decoding, identity and timing checks
  timing_diagnosis.py       # one rejected surah by hand: where its times stop fitting (needs the owner's yes for the download)
  timing_scan.py            # the scans behind it (shifted and stretched tables), loudness and numbers only
  Verified/                 # complete evidence only, not retained original audio
  status.py                 # live source progress, distinct from app selection
  Catalogue/
    adopt.py, selection.json # append-only app choice, pinned evidence hashes
    preflight.py, check_apk.py # live pinned-source availability and rebuilt-package audit
    records.py, report.py    # shared pinned-evidence reader and current documentation
    repin.py                 # takes new verdicts on lead-in tables into adopted evidence, and nothing else (timing_Lead_In_Row.md)
    timing_gaps.py           # which surahs have no usable ayah times and why, per cause and voice (read-only)
  (the photograph intake, derivation and rights moved to Quran_Resources, Code/Reciters/Pictures/)
Quran_Resources, Code/Acquisition/
  transfer.py, state.py      # shared resumable source transfer and atomic checkpoints
buildSrc/.../GenerateReciterCatalogue.kt
                             # checked Kotlin choices and surah download metadata
shared/.../core/download/kinds/SurahRecitationPacks.kt
                             # original surah MP3 + accepted original timing JSON
```

The existing generic download queue, transfer, shared-file ownership, resume, verification and removal remain the app's common delivery mechanism. There is no second audio downloader in the app. Whole-surah sources do not advertise exact juz downloads; the existing per-ayah voices retain theirs. A name search makes the growing reciter list usable without changing its visual language.

The [catalogue-startup record](catalogue_Startup.md) owns A4's repeatable profiler, inventory optimization and paired Android/JVM measurements from 2026-10-27. Complete catalogue ownership is retained; JVM registration, native preparation phases and physical-phone performance remain distinct evidence.

**Catalogue tooling grouping, 2026-10-26, after checkpoint `d8c040d`:** the root previously had nine direct files, including `adopt.py`, `preflight.py` and `selection.json`. Adding a repeated APK audit there would mix source-job operations with app adoption and package proof. Refac moved the two Python entry points into `Catalogue/` in one batch; its dry run reported zero reference rewrites. Refac does not support JSON moves, so `selection.json` moved directly to the same owner, retaining its exact bytes. `status.py`, the Gradle selection input and this workflow were updated explicitly. `Catalogue/` now has those three files and `check_apk.py`; the root has six direct files. No original audio, source checkpoint, selected identity or runtime layout changes in this grouping.

`Catalogue/check_apk.py` compares a named rebuilt APK directly with the pinned source evidence and held Raad manifest, including the two existing timing exclusions. It requires exact catalogue bytes, 114 distinct audio hashes per remote set and no bundled audio. It never selects an APK implicitly or accepts newly completed sources. The held manifest owns its `<SSS>` / `<surah>` URL templates; the audit expands those rather than guessing an address suffix.

After checkpoint `03dfec0`, `records.py` became the shared selected-evidence reader for the package audit and `report.py`; the catalogue folder has six direct files. Adoption validates the next report before publishing selection, then refreshes `current_Catalogue.md`. `report.py --write` regenerates it independently. The central backlog and listening checks link to that current record instead of repeating voice counts that drift after each batch. This small helper extraction needs no file or symbol rename; the earlier supported moves remain the Refac batch recorded above. The later source-intake grouping (Quran_Resources, `Project_Manag/Docs/Architecture/source_Intake.md`) moved the resumable transfer/checkpoint helpers to `Assets/Acquisition/` for reciter and adhan-source review; active job state and pinned selections keep their existing paths.

## Repeating the job

Run imports that write `assets_manifest.json` **one at a time**. Source verification writes its own checkpoints and remote evidence; it never writes held originals or the Quran/translation manifest.

```sh
uv run Code/Development/Assets/Reciters/inventory.py --into Scratch/Audit/reciter-sources-new
uv run Code/Development/Assets/Reciters/candidates.py \
  --snapshot Code/Development/Assets/Reciters/Sources/20261026 \
  --timing-mode matched --check-job Scratch/Audit/Voice_Expansion/verification
uv run Code/Development/Assets/Reciters/candidates.py \
  --snapshot Code/Development/Assets/Reciters/Sources/20261026 --timing-mode absent --list
uv run Code/Development/Assets/Reciters/verify.py \
  --snapshot Code/Development/Assets/Reciters/Sources/20261026 \
  --job Scratch/Audit/Voice_Expansion/verification \
  --verified Code/Development/Assets/Reciters/Verified
uv run Code/Development/Assets/Reciters/status.py --job Scratch/Audit/Voice_Expansion/verification
uv run Code/Development/Assets/Reciters/status.py --ready --job Scratch/Audit/Voice_Expansion/verification
uv run Code/Development/Assets/Reciters/status.py --summary --ready --job Scratch/Audit/Voice_Expansion/verification
uv run Code/Development/Assets/Reciters/status.py --rejected --job Scratch/Audit/Voice_Expansion/verification
uv run Code/Development/Assets/Reciters/Catalogue/adopt.py
uv run Code/Development/Assets/Reciters/Catalogue/report.py
uv run Code/Development/Assets/Reciters/Catalogue/check_apk.py androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

The checked snapshot lists **243 people, 115 timing reads and 96 complete Hafs sets whose exact source folder matches a timing read**. After deduplicating people already represented, this job has **88 candidates**. A person ID, recording-set ID and timing-read ID are different identities; never assume their numbers are equal. Match the folder and retain each ID. Published source: [reciter API](https://www.mp3quran.net/eng/api), [timing reads](https://www.mp3quran.net/api/v3/ayat_timing/reads). The provider record (Quran_Resources, `Project_Manag/Docs/External/Providers/Recitations/mp3quran_Net.md`) owns published use permission.

The same snapshot contains **155 complete Hafs sets in total**, including **59 without an exact timing-folder match**. After excluding Maher (person 102, already a native ayah-file voice) and Mohammed Ayyub (already represented by a complete timed set), the explicit absent phase has **57 further people**. Its source job started on 2026-10-27 in a separate `untimed-verification` directory. These metadata entries are not playable app choices: all 114 originals must pass before deliberate adoption. A recording without published timings advertises whole-surah playback only.

**Eligibility extraction, 2026-10-27, after checkpoint `b54f815`:** `candidates.py` now owns snapshot receipt validation and exact folder/person matching for both the verifier and metadata-only inspection; its CLI needs only the Python standard library. The default matched phase still has 88 candidates, and **94 complete/partial/rejected checkpoint files retained identical source identities** at its final checkpoint. A deliberately wrong absent-phase check rejected that old job without touching its cache. The verifier checks a job's phase under its lock before any transfer/cache cleanup. No source file, source identity or active job path moved, so no Refac file move was needed. The root has five direct Python files. `Verified/` remains one coherent per-recording data inventory; arbitrary date/number subfolders would obscure the stable selection paths.

Run the separate phase explicitly:

```sh
uv run Code/Development/Assets/Reciters/verify.py \
  --snapshot Code/Development/Assets/Reciters/Sources/20261026 \
  --timing-mode absent --job Scratch/Audit/Voice_Expansion/untimed-verification \
  --verified Code/Development/Assets/Reciters/Verified
```

An absent source declares `timing_id: null`; every fully inspected audio row records null timing URL/hash, zero timing bytes, no fit and an explicit unavailability reason. A failed request for a published timing URL never creates that state. Gradle requires the same explicit distinction and rejects missing or contradictory timing identities. Full-file MP3 probe/decode/checksum validation remains mandatory; no audio or timing is generated, repaired or substituted. Source/credit wording now qualifies ayah times as available only where supplied. The first absent-phase source's compilation/package/UI/native proof is recorded below.

Transport failures, exhausted transient HTTP failures and throttling stop the new verifier with its resumable cache intact; they no longer permanently reject an otherwise uninspected recording. Exact HTTP 404/410 and media-validation failures remain explicit source rejections, allowing independent candidates to continue. Each job retains one temporary audio file bounded to 512 MiB; running both phases permits two such caches, not an unbounded mirror. The older already-running matched worker retains its loaded implementation until restart.

On this javPc tool build, `rg -P` reported that PCRE2 is unavailable. Plain `rg -n '\b(REPRESENTED|PRIORITY|candidates)\b' Code/Development/Assets/Reciters --glob '*.py'` found the eligibility owner and verifier import without that option. The extraction preserves the verifier's imported `candidates` name for existing callers.

The `--summary` status option, added 2026-10-26, omits the growing adopted list while retaining complete-record counts, the latest checkpoint and explicit rejected-candidate count. Combine it with `--ready` to review the next adoption batch without repeatedly printing every existing voice. On 2026-10-27, `--summary --rejected` also limits each diagnostic to its first line while retaining its exact checkpoint path; omit `--summary` for the complete unchanged reason. Abdullah Qaulan's set `63` reported an incorrect BOM/GEOB metadata-frame error, and Adel Al-Khalbany's set `160` reported MP3 header/decode errors in this absent-phase run. Neither incomplete source is selected or repaired. These are source-specific failures, not a blanket exclusion of another recording by the same person. Reporting changes no gate; adoption still verifies every pinned evidence hash.

Each surah downloads completely into an explicitly disposable cache of **one audio file, at most 512 MiB**. A strong ETag permits resuming; a full response explicitly restarts the unverified prefix. Length, SHA-256, an MD5-shaped CDN ETag, MP3 stream/duration and full FFmpeg decoding are checked. RMS uses bounded PCM blocks. On 2026-10-26 its envelope was bitwise equal to the previous calculation for held Raad surahs 1 and 36. No audio is trimmed, transcoded or substituted.

The original timing response is hashed and checked for exact ayah counts/order, increasing boundaries, end duration and the existing pause-versus-control gate. Failed/unsupported timings disable follow-along for that surah; the original audio can still play whole. No timestamp or ayah is guessed. A fully rejected source never reaches `Verified/` or the app. A temporary HTTP 500 was observed and the same-source retry completed; retries never accept changed identities.

**Restart correction, 2026-10-26:** a rejected recording is skipped on the same job's restart, with its reason retained and the final rejection result still explicit. Retrying an earlier rejected source against a later candidate's one-file cache could otherwise misclassify that later prefix. A source-specific re-investigation uses `--only mp3quran.86` with a new job directory; unknown recording IDs fail. An actual worker interruption/restart preserved and reused **1,040,427 complete unverified bytes** for Abdulbasit surah 79, reran full inspection, then checkpointed it and continued to surah 80. The earlier Nasser rejection was skipped without clearing that cache. Reuse is not proof of integrity until full inspection passes. A probe's ordinary media-error exit rejects that source; a terminated probe stops for host inspection.

`status.py --rejected --job PATH` prints each rejected recording and its exact stored diagnostic, independently from accepted timing exclusions. The 2026-10-26 checkpoint also rejected Abdullah Khayyat (set 61, PNG/media error in surah 4), Abdulmohsen Al-Qasim (set 67, MP3 header/decode error) and Abdulmohsin Al-Obaikan (set 69, media probe errors in surah 36), alongside Nasser Alqatami (set 86, surah 75). Even an FFmpeg/FFprobe exit of zero is not clean verification when its error channel reports these media failures. Those four sets remain outside selection. This records technical findings without changing, stripping or substituting the original files.

The later 2026-10-26 source checkpoint also rejected Haitham Aldukhain (set 273, MJPEG probe errors in surah 2) and Mohammad Al-Tablaway (set 106, invalid embedded PNG signature in surah 1). Both remain outside selection, with their full source-job diagnostics retained. An audio-only reinterpretation or repaired container would require a separate explicit source review; neither was used to make this batch pass.

The resumed job additionally rejected Sahl Yassin (set 32) after FFmpeg reported an MP3 header/decode error. Seven candidates are explicitly rejected at this checkpoint. The next seven complete sets were adopted with their exact evidence hashes, bringing the selected catalogue to the count generated in [current catalogue](current_Catalogue.md). No source repair, guessed timing or unfinished recording enters that selection.

`Verified/` means **full audio was inspected remotely**, not that its original binaries are held locally or mirrored by us. The evidence retains URLs, hashes, byte counts, duration, bitrate, date and timing reasons. The temporary audio is discarded after its checkpoint. This keeps disk use bounded. The final selection pins complete evidence hashes and appends choices in adoption order; a running background job cannot silently change a build's selection. Future voices append after existing ones so their marks remain stable.

`preflight.py --reciter` takes the source recording ID (`mp3quran.217`), not the storage-folder ID (`mp3quran-217`); the wrong one fails before anything is downloaded.

## Looking at one rejected surah

When a surah is rejected for its times and someone needs to know why, `timing_diagnosis.py` (with `timing_scan.py`, its scans) looks at that one surah. It never writes or invents a time and never reads text. The download is one file, so it needs the owner's yes for that file (name, source, size), it goes into its own empty folder outside the repository, and it is deleted afterwards:

```sh
uv run Code/Development/Assets/Reciters/timing_diagnosis.py fetch   --recording mp3quran.259 --surah 2 --cache DIR
uv run Code/Development/Assets/Reciters/timing_diagnosis.py explain --recording mp3quran.259 --surah 2 --cache DIR
uv run Code/Development/Assets/Reciters/timing_diagnosis.py discard --recording mp3quran.259 --surah 2 --cache DIR
```

`fetch` proves that file and table are the ones `verify.py` inspected (size, SHA-256). `explain` takes minutes: it runs the standard pause gate without its length rule over the whole table, then over stretches of 30 boundaries (each moved by up to 800 s), then over the whole table stretched and moved, and lists the sound before the first and after the last ayah. A table that is only shifted or stretched shows a clear peak (a fitting table has a pause at nearly every boundary, unrelated places about 30 to 50 percent), a table of another take shows none: on synthetic loudness with the same pause rate the scan found a planted stretch of 1.095 and a planted shift of 40 s at 100 percent, and the pauses of an unrelated table reached 73 percent at best. What it finds is evidence for the owner and the source, never a correction: the app keeps playing such a surah whole until a verified table exists. First use and result: set 259, surah 2, in [known issues](known_Issues.md). `explain --without-lead-in` looks at a table whose first row is a lead-in numbered 0 as if that row were not there (the ten voices of [Timing tables with a lead-in row](timing_Lead_In_Row.md)); it is for looking only, and any other shape stops it with its numbers. Read its pause lines with care: the gate judges only from 8 boundaries (`MIN_BOUNDARIES` in `check_timings.py`, so never a surah of fewer than 9 ayat), and on a recitation that pauses very often even 100% at the times says little, so compare it with the controls and with the shifted copies before calling it a fit.

## Limits that remain

- Where a source publishes a timing shape the strict parser does not accept, the whole recording plays and follow-along is explicitly unavailable. The profile says so and nothing is inferred. [Current catalogue](current_Catalogue.md) owns the coverage of each voice. Ten voices publish such a shape (one row too many) for nearly every surah, and a quarter of all surah recordings play whole for one reason or another: why, how to count it and what is open is in [Known reciter issues](known_Issues.md#a-surah-that-plays-whole-with-no-ayah-shown).
- The checks are technical: every file decoded and hashed, durations, timings against the ayah counts. They are not an independent listening review of any recitation.
- A changed provider response fails visibly. The app never adopts it automatically, and no audio or original timing response is in the APK.
- Real Android listening, the scheduled adhan and iOS still need their device owners. Headless playback adapters are silent and the emulator's audio is off.
- The Scratch checkpoints of the intake are disposable: deleting them loses intake progress, never an adopted app choice.
