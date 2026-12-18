# Ya-Sin run: one surah through the whole process

**Owner request, 2026-10-29:** take one reciter (Raad Al-Kurdi), run one surah through the complete process first, then the whole Quran for him, and write down every gotcha, so that other reciters without published timings go faster, inshallah. Ya-Sin (36, "Yaseen" in the Tanzil metadata) is the first clean surah. **Result: the process works end to end for a second surah with 3 Whisper calls and no new invention; 83 of 83 ayahs have an unapproved text-inspection draft. The owner listened to four of them (60, 61, 69, 70) and found our boundaries correct, including the one place where the provider's times differ by 4.3 s; no ayah is approved in the player.** Nothing is adopted by the app.

## Source and why this surah

- Audio: the MP3Quran copy of Al-Kurdi already held as `Audio/MP3Quran/raad-kurdi-r1/036.mp3` (729.5 s, 83 ayahs). Arabic: the one imported Tanzil text. The provider's published times for the same file (`raad-kurdi-r1-timings/036.json`) are only a locating reference, never the truth.
- Al-Ma'idah was a poor first surah: the [speaker check](speaker_Consistency.md) found three sound switches in its file. The same check's single-surah control finds Ya-Sin one steady sound (split cosine 0.98 with WeSpeaker, 0.95 with ERes2Net, against 0.93 and 0.52 for Al-Ma'idah). That is consistency of sound, not proof of one speaker, and the whole Ya-Sin file was not run through it yet.
- The Quran Central (Quran_Resources, `Project_Manag/Docs/External/Providers/Recitations/quran_Central.md`) copy was not used: it states no terms and mixes recordings.

## What was run

| Step | Result |
| --- | --- |
| Frozen plan | 3 windows owning 0 to 298 s, 298 to 596 s and 596 to 729.5 s, with one second of context on each side where there is a neighbour; 733.5 s submitted in total |
| Whisper turbo calls | 3 (window 3 stopped the job once, see below); 94,477 raw response bytes retained; no retry |
| Merged observations | 740 words (midpoint inside each window's core) |
| Phrase anchors | exact phrase evidence for 81 of 83 ayahs; both strict endpoints for 53 |
| Text inspection | 734 source words: 688 match the model exactly (the separate model-mark view adds none); 42 difference groups, all one substituted word or two merged or split words, plus three subtitle-credit words after the last ayah |
| Drafts | 15 endpoints mapped by context between exact neighbours (none borrowed or interpolated), so 83 of 83 drafts have both bounds; every mapping is contiguous with its neighbours |
| Against the published times | 66 of 83 starts and 64 of 83 ends within 0.5 s; the only gap over 2 s is at ayahs 69 and 70 (4.3 s), the next largest is 1.7 s |
| Listening approvals in the player | 0 of 83 (its journal holds only drafts) |
| Owner's hearing, 2026-10-29 (not approvals) | ayahs 60, 61, 69 and 70: our green markers are correct |

Numeric proof without any text: [report.json](Reference/Chunked_Yasin_20261029/report.json). The private cache (raw responses, packets, decisions) is `Local_Data/Audio_Timing/Cloudflare/Whisper_Turbo/38b11b5aa045130b01a68a800558e970fe48d2625f9e91b1d4b42411d2740bd8/`.

## What we found

1. **One real disagreement: the end of ayah 69 and the start of ayah 70.** Ours puts it at 578.4 s, the provider's at 582.7 s, a gap of 4.3 s. Both sides of our boundary match the source text exactly, so text could not decide it. **Settled by the owner's hearing on 2026-10-29: our boundary is correct at ayah 69 and ayah 70, so the published 582.7 s is 4.3 s late there.**
2. **A steady offset.** Apart from ayahs 69 and 70, our starts and ends are earlier than the published ones in 79 of 81 ayahs, by about 0.3 s at the median. Either Whisper's word times lead the sound or the provider's times lag it. A start that is early only adds lead-in, but an end that is early can cut the last word short, so it matters for ends. The owner also found our boundaries correct on ayahs 60 and 61, where ours are 0.2 to 0.9 s earlier than the published ones (ayah 60 ends at 505.0 s against 505.92 s). That points to the provider's times running late, not Whisper's leading, but it is four boundaries out of 166, and a listen to ends that are early by 0.3 s or more on other ayahs is still open.
3. **Whisper writes words into silence.** The recording is silent from 715.8 s to its end at 729.5 s (ffmpeg `silencedetect`, below -60 dB). Whisper still returned three words of subtitle-credit text at 724.6 to 728.1 s. They stay in the raw response and in no ayah draft. Check the last seconds of every file this way.
4. **A zero-length first word stopped window 3.** Its call returned a complete response, but whole-clip validation refused it because the first word, inside the one second of context before the window's core, had zero length. The job stopped as designed and nothing was resubmitted. The fix was to validate only what a window owns, strictly, and to list a failing context word instead of failing the window. The rule, its limits and the code are in [Cloudflare Whisper](../../Setup/Cloudflare/whisper.md).
5. **Helpers must not drift under a new job.** The chunk helpers were generalised from Al-Ma'idah to any surah during this run. The Al-Ma'idah plan still verifies offline and reports `helpers_changed_since_plan`; new inference refuses a drifted plan. Details and the `just` commands are in the same page.
6. **The opening formula is part of the source row of ayah 1.** Its first four words match the recording exactly (model words 0 to 3, ending at 6.0 s), after about 2.9 s of silence. The packet counts them out of the first ayah by design, so the draft of ayah 1 starts at the letters at 6.0 s.

## Repeat for another surah

Each command is offline unless it says inference. Replace `NN` with the surah number and use a new folder.

```sh
just cloudflare-chunks-prepare Local_Data/Audio_Timing/Experiments/Surah_NN_Chunks NN
just cloudflare-chunks-plan Local_Data/Audio_Timing/Experiments/Surah_NN_Chunks/plan.json
# Inference, only after the owner approved it:
just cloudflare-chunks-run Local_Data/Audio_Timing/Experiments/Surah_NN_Chunks/plan.json 16
just cloudflare-chunks-merge Local_Data/Audio_Timing/Experiments/Surah_NN_Chunks/plan.json
uv run Code/Development/Assets/Timing/Evaluation/Full/Chunks/score.py --plan Local_Data/Audio_Timing/Experiments/Surah_NN_Chunks/plan.json
```

Then, with `CACHE` the folder merge printed: write the strict packet and the model-mark packet (`Review/Inspection/packet.py --cache CACHE`, and again with `--model-marks`), read both, write `Reviews/Agent_Text/decisions.json` (the schema and an example are in the Al-Ma'idah cache), run `record.py`, then `report.py --out` into a new `Reference/` folder here. The player takes the cache as its second argument: `just timing-review 18470 CACHE`. The review code reads the surah, its title and its ayah count from the cache and the Tanzil metadata, so nothing else is typed per surah. The only reciter it accepts is Al-Kurdi's exact selected file; another reciter needs that one check generalised first.

## Open

The Whisper timing work is on hold by the owner's decision of 2026-10-29; nothing below is scheduled. [Status and how to resume](linker_Audio_Timing.md#status).

- The offset question (finding 2) on more ayahs, then a listening pass over the rest of the surah in the player; approvals there need the player's own steps.
- The speaker check on the whole Ya-Sin file; `Evaluation/Speaker/run.py` is still written for Al-Ma'idah.
- The whole Quran for this reciter needs a per-surah loop and an owner-approved higher call and seconds bound; the current limits (16 calls, 4500 s) are per job and fit one surah.
- Surah 55 shows two blocks of sound in the speaker check and has not been examined.
