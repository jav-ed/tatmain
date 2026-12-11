# Al-Ma'idah window pilot

**Order update, owner 2026-10-27:** first try one five-minute excerpt of Raad Al-Kurdi's Al-Ma'idah, inspect Turbo's output, then decide segmentation/review rules. This replaces the tentative three-minute/quiet-cut first experiment. The [six-reciter plan](broader_Turbo_Pilot.md) remains queued after this check. The original Arabic and recordings stay unchanged; candidate words never become source text.

## Committed input and limits

Use the first **300 decoded seconds**, starting at zero, from the held `Audio/MP3Quran/raad-kurdi-r1/005.mp3`. Its manifest identity is 67,164,895 bytes, SHA-256 `52f106b9090db0e3aaadcb0275e2ef25b1b66f2bb4c2b9c881823ac1c924a086`; container duration is 4196.336313 seconds. The original is read-only. The matched `005.json` has 120 published ayah intervals, SHA-256 `cfabd17057ed7116434741788a1afad84db5c1a8cb5a0e7efc1e29f2f661b019`.

Prepare a separate mono 16 kHz PCM WAV, limited to **300 seconds/10 MiB**. Send **one explicitly requested Turbo call**, with the same Arabic transcription settings and no prompt-supplied Quran text. At the currently recorded model rate this is an estimated $0.002565 before free allowance. Refuse redirects and automatic retries. Keep the complete untrusted response, including recognized words, privately under the [mandatory retention contract](../../Setup/Cloudflare/retention.md#persistent-paid-response-cache-and-original-inputs), plus numeric request/response diagnostics even when validation rejects the result. An unusable response must remain inspectable without another call.

The published intervals put ayahs 1 through 5 inside the window, with ayah 6 crossing its end. Index full unchanged source rows by byte spans; distinguish complete versus edge ayahs when scoring omissions. Publisher intervals are coarse anchors, not independent word-level labels. No Arabic text is shortened or rewritten to fit the window.

## Review plan

Inspect exact, order-preserving source matches and repeated-word ambiguity, timestamp validity, substantial activity omitted from the recognized span, and word intervals covering long quiet regions. Use RMS and spectral measurements at declared thresholds to locate candidate pauses; quiet recitation, breathing and noise must not automatically become cuts or erased audio.

The owner's suggested next strategy is to cut at confident pauses after at least a minute and before a chosen cap, with exact original offsets and sufficient context around boundaries. Decide those parameters from this first output. A numeric correction needs a recorded reason and evidence; a guessed boundary is not a correction. Matching the intended written word does not prove its acoustic start/end.

The [Cloudflare workflow](../../Setup/Cloudflare/linker_Cloudflare.md) owns account/Fnox handling. Place reusable window/acoustic/report tools under `Code/Development/Assets/Timing/Evaluation/`, numeric durable evidence beside this report, and disposable WAVs/plots in Scratch. If validated later, reviewed recording-specific timing files can use our own hosting as already recorded in the [broader plan](broader_Turbo_Pilot.md).

## Five-minute result, 2026-10-27

**Owner acceptance update:** the standard target is **ayah-level matching/highlighting**; word-level matching is an optional later improvement. The word statistics below are diagnostics and do not gate the standard feature. The ayah-specific review is recorded below as it is completed.

Cloudflare accepted the 9,600,330-byte WAV (4,800,000 frames, SHA-256 `b40c2f195b78d0cd08abb60c5a48dece8eb9067b6efd6f5dc132e8566fa73cef`). The single call completed in **16.417 seconds**, returning **239** positive, ordered word intervals inside the 300-second window, across 25 segments. No retry was made. Its estimated cost before free allowance is the $0.002565 above; account billing/quota balance was not inspected.

The unchanged source has **278** words in the six intersected ayah rows. Across **complete ayahs 1–5**, **201/216** words have unambiguous exact anchors; **14** have no exact anchor and **one** is ambiguous. Ayah 6 is cut by the window, so its 35 unmatched and two ambiguous words are recorded but not scored as omissions. These counts are textual anchors, not an acoustic accuracy or word-error score.

| Ayah | Whole in window | Source words | Exact unambiguous | Ambiguous | Unmatched |
| --- | --- | --- | --- | --- | --- |
| 1 | Yes | 28 | 17 | 0 | 11 |
| 2 | Yes | 53 | 53 | 0 | 0 |
| 3 | Yes | 61 | 59 | 0 | 2 |
| 4 | Yes | 31 | 29 | 1 | 1 |
| 5 | Yes | 43 | 43 | 0 | 0 |
| 6 | Partial | 62 | 25 | 2 | 35 |

The first returned word starts at **27.30 s** and the last ends at **299.86 s**. **9.06 seconds of frames above -45 dBFS lie outside that span**, principally near the opening. Energy does not prove which words were spoken, but these regions and the 11 unmatched words of ayah 1 need review before release. Model-reported Arabic probability 1 is not independent approval.

The initial RMS check used 20 ms frames, fixed -50/-60 dBFS thresholds, quiet runs of at least 0.4 seconds, and Hann-window FFT energy in 100–4000 Hz. It flagged zero word intervals and found **no such quiet cut between 60 and 180 seconds**. This is a detector limitation, not proof of correct word timing or continuous speech. The waveform remains fairly loud even between many phrases; it needs a voice-aware diagnostic before choosing pause cuts. Versions: NumPy 2.5.4 and Matplotlib 3.11.2, installed only in the script-managed uv environment.

**Verdict at this checkpoint:** five-minute uploads work and give useful anchors, but direct automatic publication is not justified. Investigate a lightweight CPU voice detector against this same WAV; do not buy another inference merely to adjust an offline detector. No listening approval or numeric timing correction has been recorded.

Durable evidence is grouped under [input provenance](Reference/Maidah_Turbo_20261027/Input/provenance.json), [model output](Reference/Maidah_Turbo_20261027/Model/candidate.json), [source comparison](Reference/Maidah_Turbo_20261027/Model/comparison.json), [review summary](Reference/Maidah_Turbo_20261027/Review/summary.json), [numeric review queue](Reference/Maidah_Turbo_20261027/Review/queue.json), [acoustic flags](Reference/Maidah_Turbo_20261027/Review/acoustic.json) and overview plot. They contain source identities/numbers, no generated Quran text or credentials; the WAV remains disposable.

## Bounded opening check

After the completed five-minute call, one additional **60-second window at original offset 16 seconds** is selected to diagnose the missing opening. The offset retains context before the first voice activity detected at about 16.672 seconds. This is a new, targeted input, not a retry of an uncertain request. Retain both outputs and compare original-clock ayah starts; do not silently replace the original result. The additional estimate is $0.000513 before free allowance; total planned inference for these two windows is $0.003078. No whole-surah job is selected.

The targeted opening request succeeded: **27/28** words of the complete first ayah have exact anchors (versus 17 in the five-minute context). Its body-start candidate is **23.060 s**, 0.680 s before the provider's 23.740 s. The main window had no direct start anchor there. Reprocessing recovered textual/start evidence but did not produce a listening-approved boundary; keep it as a separate candidate.

## Ayah-level result and voice detection

At the owner's revised target, all **five complete ayahs are identifiable**. Five direct start anchors for ayahs 2–6 differ from the published starts by **0.24–0.38 seconds**, median **0.32 seconds**. The first-ayah start remains a review case; partial ayah 6 is not required to match words outside the excerpt. [Ayah review](Reference/Maidah_Turbo_20261027/Ayah/ayah_review.json) and [opening recheck](Reference/Maidah_Turbo_20261027/Opening/Ayah/ayah_review.json) retain these distinctions.

The lightweight [Silero VAD](https://github.com/snakers4/silero-vad) is MIT, including the upstream's stated model distribution. The pinned reference clone and licence are in [repos](../../Setup/repos_List.md); adapted state/context code retains `Evaluation/silero_Notice.txt`. The unchanged ONNX model is 2,327,524 bytes, SHA-256 `1a153a22f4509e292a94e67d6f9b85e8deb25b4988682b7e174c65279d8788e3`. It processed this five-minute WAV in **2.278 seconds on one CPU thread** with ONNX Runtime 1.31.1; no GPU or Torch was installed.

At speech probability below 0.2 for at least 0.4 seconds, it found gaps **0–16.672 s**, **21.536–23.712 s** and **205.536–206.400 s**, with no such cut between 60 and 180 s. At 0.35, an additional candidate at **113.856–114.368 s** is near the published second-ayah end (113.960 s); its center is 114.112 s. The looser threshold also marks regions inside ayahs, so neither VAD nor energy alone may automatically declare a safe verse cut. The gap end at 23.712 s is only 0.028 s from the published first-ayah start, a useful review cue, not manual approval. [Voice proof](Reference/Maidah_Turbo_20261027/Voice/voice.json) keeps thresholds, model identity, runtime and limitations.

**Next owner request:** test the full recording as one input, still targeting ayah-level output. Manual review is explicitly mandatory, including corrected boundaries, before anything is published. The completed window experiments remain evidence and are not overwritten by the full test.
