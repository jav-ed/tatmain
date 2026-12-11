# Cloudflare Whisper turbo pilot

**2026-10-27 verdict: keep the working API integration and Turbo as a promising source of rough anchors; do not adopt these timings for word highlighting.** One short recording is not a Quran-domain evaluation. The [maintained Cloudflare workflow](../../Setup/Cloudflare/linker_Cloudflare.md) owns credentials, commands, request settings and pricing. The [audio-timing overview](linker_Audio_Timing.md) owns the known-text alignment plan and other compute choices.

## What actually ran

The owner authorized a small real Cloudflare pilot, supplied the jav Gmail account's credentials for Fnox, and selected `@cf/openai/whisper-large-v3-turbo`. The token/account ID were stored outside this repository with account-identifying comments. No Cloudflare MCP server or GPU was needed.

We used the complete **Raad Al-Kurdi, MP3Quran set 221, surah 112** recording already held under the provider's reviewed copying permission. FFmpeg decoded a separate mono 16 kHz signed 16-bit WAV without clipping, silence removal or VAD. The imported Tanzil simple-clean Arabic was read unchanged and indexed by original byte spans, including the source's opening in its first row. No model transcript replaced or modified any source text, and no new content was downloaded/adopted.

| Input | Identity |
| --- | --- |
| Original recording | `Audio/MP3Quran/raad-kurdi-r1/112.mp3`, 324,452 bytes; SHA-256 `a50aac7fb924f2ef03494f14b7ff3e26784ee282c29785ca7123bcbc6a3f9559` |
| Analysis WAV | 602,172 bytes, 300,931 frames, 18.8081875 seconds; SHA-256 `98d06e302126905393a77dcdb5a47f6df9362d95e0aa9193189f72d3d81d2c9c` |
| Arabic reference | `Text/Tanzil/quran-simple-clean.txt`, 781,176 bytes; SHA-256 `228df2a717671aeb9d2ff573002bd28d6b3f973f4bc7153554e3a81663d67610`; 19 imported words across four ayah rows |
| Published ayah timing | `Audio/MP3Quran/raad-kurdi-r1-timings/112.json`; exact manifest identity retained in the input receipt |

Original recording, timing and Arabic hashes/read-only state were checked before preparation and again during post-call review. Their manifests were not changed.

## Results and the comparison gotcha

Two explicit calls succeeded in **2.218 and 2.716 seconds**. Both returned the same 20 numeric word intervals, all ordered and within the clip, with no overlaps. The second response had two segments and reported Arabic, language probability 1, and equal original/after-VAD duration. A model's reported confidence is not independent accuracy proof; its hosted weight revision was not exposed/pinned.

The first comparison found zero exact matches because it compared whole ASR word units including delimiter whitespace. The second run verified that **all 20 units carry such whitespace**. Extracting only that model metadata produced **18 of 19 exact, source-ordered, unambiguous anchors**. The imported strings were never stripped, normalized or repaired; source/model tokens had no combining marks or punctuation in this particular sample. Numeric codepoint-distance diagnostics retain limited mismatch evidence, but cannot recover discarded recognized words. **Correction, 2026-10-28:** all future calls must also preserve the complete untrusted response privately under the [retention contract](../../Setup/Cloudflare/retention.md#persistent-paid-response-cache-and-original-inputs).

**Unresolved:** surah 112, ayah 2, word 1. Model observations 8 and 9 lie between its neighbouring exact anchors, but neither is an exact in-order match for that word. Matching a similar word elsewhere would select the wrong occurrence. We keep this word unresolved and assign no replacement, merged, interpolated or guessed timing to it. The 18-anchor count is not a word-error-rate or word-boundary accuracy score.

## Coarse timing comparison

These are signed candidate-minus-provider differences. Provider ayah intervals are not independently reviewed word-level ground truth: they can include pauses and use different boundary conventions. The first imported word is not assumed to be the provider's first-ayah start, so that start is deliberately unscored.

| Ayah | Candidate first-word start minus provider start | Candidate last-word end minus provider end |
| --- | --- | --- |
| 1 | Unscored opening | -0.452 s |
| 2 | Unresolved first word | -0.494 s |
| 3 | -0.494 s | -0.619 s |
| 4 | -0.619 s | -0.754 s |

This is evidence of boundary disagreement, not a measured acoustic error. No per-word listening annotation was performed, and we have no reviewed word-level reference for this recording. Do not shift every timestamp by a constant, spread a phrase's duration across its words, or assume a correct written match proves a correct start/end.

## Durable evidence and limits

- [Input identity and source spans](Reference/Cloudflare_Turbo_20261027/input.json): original hashes, WAV clock, unchanged reference byte offsets and FFmpeg version.
- [Numeric model observations](Reference/Cloudflare_Turbo_20261027/candidate.json): second call's timings, model/settings, response metadata, latency and review-required status.
- [Exact comparison and numeric distances](Reference/Cloudflare_Turbo_20261027/comparison.json): ambiguity-aware source anchors, unresolved references and raw-codepoint distances without recognized text.
- [Coarse review](Reference/Cloudflare_Turbo_20261027/review.json): ayah comparisons and explicit `app_adoption=false`.
- [Both requests](Reference/Cloudflare_Turbo_20261027/requests.json): call dates, hashes, settings, latency and estimated cost; actual invoice/free-quota balance was not inspected.

These files contain references/numbers, not Quran text, ASR text, encoded audio or credentials. The WAV remains disposable in Scratch; durable findings do not depend on that copy. The initial older-Whisper helper had only a silent offline preflight before the owner selected Turbo; no older-model inference was run. The second Turbo call was an explicit comparison-tool refinement after learning about whitespace, not an automatic retry of an uncertain request.

Keep Turbo for further bounded ASR-anchor experiments, inshallah. The next alignment evaluation needs reviewed word boundaries, longer pauses, repeated passages, mismatches and more than one reciter. A known-text acoustic aligner could resolve gaps, but its Arabic support/model licence and chosen GPU runtime still need checking. Do not infer that Cloudflare exposes such an aligner simply because it exposes Whisper. **A3 remains open** in [Listening](../../Descr/Features/Open/listening.md); no app/runtime/UI change was made.
