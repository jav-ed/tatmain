# Speaker consistency check

**Why, 2026-10-29:** the owner reported that the Al-Ma'idah cuts of ayah 1 and ayah 65 sound like different reciters, and the [listening request](../../Setup/reviewed_Ayah_Timing.md) was withdrawn. The owner's direction is one reciter, Al-Kurdi, taken through the whole process first. This page measures, locally and without Cloudflare, whether a recording keeps one voice. It is evidence for the owner's listening, never an identification of a speaker and never a timing approval.

## What it does

Each recording is cut into 4-second windows (2-second hop, voiced windows only: 1911 for Al-Ma'idah). A pretrained speaker model turns a window into a vector, and the cosine between two vectors says how alike the two sounds are. Two models of different design are used so one model's quirks on chanting cannot decide the result: WeSpeaker ResNet34-LM and 3D-Speaker ERes2Net, both Apache-2.0, run through sherpa-onnx 2.0.1. Controls show what to expect: three other surahs of the same MP3Quran set (36, 55, 67), eight other reciters (the per-ayah editions, surah 5 ayahs 1 to 20), and the same Al-Kurdi moments re-encoded at 64 kbps to measure what the file format alone moves.

```sh
just timing-speaker-fetch                                  # once: about 53 MB into Local_Data/Audio_Timing/Models/Speaker, SHA-256 pinned
just timing-speaker Scratch/Audit/Speaker_NEW              # about 19 minutes on CPU; report.json, overview.png, vectors
uv run Code/Development/Assets/Timing/Evaluation/Speaker/blocks.py --run Scratch/Audit/Speaker_NEW
```

The code lives in `Code/Development/Assets/Timing/Evaluation/Speaker/`. Numeric proof without audio or text: [report.json](Reference/Speaker_20261029/report.json).

## Result for Al-Ma'idah (Al-Kurdi, set 221)

| Measure | WeSpeaker | ERes2Net |
| --- | --- | --- |
| Ayah 1 against ayah 65, cosine of their centres | 0.86 | 0.32 |
| Same-set surahs against other reciters, chance of ranking right (0.5 none, 1 perfect), versus ayah 65 / ayah 1 | 0.55 / 0.72 | 0.98 / 0.88 |
| Same moments at 64 kbps, median cosine | 0.99 | 0.96 |
| Split of the recording into two groups, cosine of the group centres (single surahs: 36 / 55 / 67) | 0.93 (0.98 / 0.97 / 0.95) | 0.52 (0.95 / 0.56 / 0.91) |

ERes2Net separates the reciters well and WeSpeaker barely does here, so ERes2Net carries the weight. It finds **three switches**, each at the start of an ayah: ayah 12 (448 s; published start 443.8 s), ayah 51 (2066 s; 2063.9 s) and ayah 65 (2386 s; 2380.1 s). Ayahs **1 to 11 and 51 to 64** (19% of the windows) sound alike and unlike the rest; ayahs **12 to 50 and 65 to 120** (81%) form the other sound. WeSpeaker is noisier but shows the same large blocks. Surahs 36, 55 and 67 of the same set resemble the second sound (median 0.66 against 0.31 for other reciters), so it is the typical sound of this set.

A format change does not explain it: the codec copy keeps 0.96 where the two sounds differ at 0.32. Switches that land on ayah starts fit a file joined from several recordings.

**Owner's hearing, 2026-10-29:** the owner first heard different voices in two excerpts of this file (23.7 to 47.3 s and 2380.1 to 2399.3 s) and listened again the same day: they are separate reciters. The models did not discover this; they measured it afterwards and located where the sound changes. The finding is tracked in [Known reciter issues](../../Assets/Reciters/known_Issues.md).

## What this does not show

- A sound is not a speaker. A second reciter and a second recording session of the same reciter (another room, microphone or mastering) look the same to these models. Only the owner's ears can tell them apart.
- Surah 55 also splits under ERes2Net (0.56), so similar joins may exist in other files of the set. Not examined yet.
- The first 23.7 s before ayah 1 hold only two voiced windows, so the opening is not covered. The models were trained on English speech, not chanting, which is why the controls matter.
- No listening approval, no change to any timing and no claim about who recites.

## Next (on hold since 2026-10-29, with the Whisper work)

1. Partly done: the owner heard the separate reciters twice. Still open: short, concrete listening at the three switches (about 10 seconds either side of ayah 12, 51 and 65), asking one question: do the voice or the room change here?
2. A sweep of all 114 Al-Kurdi surahs at a wider hop (about an hour per model) to see where such blocks occur and which surahs are clean. Surahs 36 and 67 look single-sound; surah 55 does not.
3. Take one clean surah through the whole process first, then widen.

## Gotchas

- `uv` pulls `sherpa-onnx-core` (10.1 MiB) beside the 4.1 MiB wheel.
- The upstream release tag really is spelled `speaker-recongition-models`.
- A model file is only trusted after its SHA-256 matches the pin in `models.py`; a mismatch deletes the temporary download and stops.
- `ffmpeg` needs `-map 0:a:0` for these MP3s because they carry a cover-art stream.
