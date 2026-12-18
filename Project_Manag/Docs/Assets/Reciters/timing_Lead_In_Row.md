# Reciter timing tables with a lead-in row

**Status: the rule is built (owner's word of 2026-11-30), the recordings are not checked again yet.** Until then nothing changes for the listener: the surahs concerned play whole and say so, because the adopted evidence still refuses their tables. What is left is the check of the audio, which needs the owner's yes for its download, and taking in its result (steps below).

Ten voices of MP3Quran publish an ayah-time table whose first row is a lead-in numbered 0, for nearly every surah: 1,130 of the 10,374 surah recordings of the appended voices. Our table check accepts only the ayat 1 to N, so it refuses the whole table and the surah plays whole. On one surah per voice, with the lead-in row set aside, seven of the ten voices pass the same length and pause checks as every other voice. The rule stands in two places, the pipeline and the app's table reader, and the audio of the ten voices (11.7 GB) is checked again before any of their times is used.

## What the listener sees

On these recordings the reader offers "Listen from the start" in place of "Listen from here", the player says that no ayah is shown for the recording, the reciter page says in how many surahs the ayah is followed, and a selection or "repeat each ayah" says plainly that it cannot be done. All the causes of such a surah, with their counts, are in [Known reciter issues](known_Issues.md#a-surah-that-plays-whole-with-no-ayah-shown). This page is about the one cause that looks cheap to fix.

## The ten voices

Sizes come from the evidence (`uv run Code/Development/Assets/Reciters/Catalogue/timing_gaps.py --voices`). The proof surah is the smallest recording of at least 20 ayat of the voice (`--proof-set`).

| Voice (recording) | Recordings | Audio | Proof surah | Pauses at the times / elsewhere | Result |
| --- | --- | --- | --- | --- | --- |
| Mohammed Siddiq Al-Minshawi (`mp3quran.112`) | 113 | 1,618 MB | 92 (21 ayat) | 100% / 57% | ok |
| Ahmad Nauina (`mp3quran.9`) | 114 | 1,744 MB | 90 (20 ayat) | 95% / 38% | ok |
| Ali Hajjaj Alsouasi (`mp3quran.77`) | 114 | 1,775 MB | 67 (30 ayat) | 100% / 69% | ok |
| Abdulbasit Abdulsamad (`mp3quran.53`) | 114 | 449 MB | 92 (21 ayat) | 100% / 74% | weak |
| Akram Alalaqmi (`mp3quran.10`) | 114 | 1,619 MB | 90 (20 ayat) | 100% / 74% | weak |
| Ibrahim Al-Akdar (`mp3quran.1`) | 112 | 702 MB | 92 (21 ayat) | 100% / 77% | weak |
| Khalid Almohana (`mp3quran.159`) | 112 | 624 MB | 92 (21 ayat) | 100% / 85% | weak |
| Abdullah Al-Johany (`mp3quran.62`) | 113 | 1,114 MB | 92 (21 ayat) | 80% / 66% | no match |
| Abdullah Basfer (`mp3quran.60`) | 112 | 1,418 MB | 92 (21 ayat) | 90% / 78% | no match |
| Emad Hafez (`mp3quran.78`) | 112 | 605 MB | 90 (20 ayat) | 100% / 85% | no match, a hair under the margin |
| Together | 1,130 | 11,668 MB | | | |

"At the times" is the share of the table's boundaries between ayat that lie on a pause of the recording. "Elsewhere" is the same share for the table moved by 3 and 5.5 seconds either way (the controls of the gate). The gate says *ok* from 65% and 30 points over the controls, *weak* from 15 points, otherwise *no match* (`check_timings.py`, Quran_Resources). Today's pipeline accepts *ok* and *weak*: 1,563 recordings are accepted as *weak* already.

## What the table looks like

The Timing API of MP3Quran sends one object per ayah with `ayah`, `start_time` and `end_time` in milliseconds, and a page rectangle and link that the player does not use. For these voices the list has N + 1 rows: the first is numbered 0, starts at 0 ms, has no page data and ends exactly where ayah 1 starts, and then come the ayat 1 to N in order. Example, Abdulbasit Abdulsamad, surah 1: 8 rows for 7 ayat, the lead-in runs from 0 to 4.5 seconds. In the ten proof surahs the lead-in lasts 2.6 to 8.4 seconds and is mostly sound (58% to 88% of its 20 ms frames are louder than a quarter of the usual loudness of the recitation). What is recited in it was not listened to.

`check_times` (Quran_Resources, `Code/fetch_mp3quran.py`) refused every table that is not exactly the ayat 1 to N with "lists 8 ayahs, the surah has 7, or they are not 1 to 7 in order", as the first gate of `inspect_audio.py`, so the length gate and the pause gate never ran on these tables. That is the state of the adopted evidence.

## What was established

All downloads were made with the owner's yes, checked against the evidence (size and SHA-256 equal to what the catalogue check saw on 2026-10-26) and deleted afterwards. Nothing was accepted into the app.

- **The extra row is a lead-in.** Two tables of Abdulbasit Abdulsamad (surahs 1 and 112) and one table of every other voice have the shape above. The recordings end 0.0 to 0.9 seconds after the last row, so each table ends where the file it describes ends.
- **Two short surahs prove nothing.** The pause gate judges only from 8 boundaries (`MIN_BOUNDARIES` in `check_timings.py`), and surahs 1 and 112 have 7 and 4 (6 and 3 without the lead-in). On that recitation even a perfect result says little: the same table moved sideways still hit a pause 83% to 100% of the time. So the proof takes a surah of about 20 ayat.
- **The proof on ten voices** is the table above: with the lead-in set aside, three voices say *ok*, four *weak* and three *no match*. Seven of ten pass on the surah tested, and the three that do not stay refused by the same gates.
- **What it does not show.** It is one surah per voice, so how many of the 114 surahs of a voice pass is only known after a full check. *Weak* means the table fits but the recitation pauses so often that the margin is small.

## The rule

A first row numbered 0, with `start_time` 0 and an `end_time` above 0 that equals the `start_time` of ayah 1: this row is set aside and the rest is used exactly as published. Every other shape stays refused whole with its numbers (a row 0 that does not meet ayah 1, that is not first, that comes twice, a gap in the numbers, a row after the last ayah). Nothing is shifted, renumbered or stretched. It is written once on each side, and **both sides must accept exactly the same tables**:

- **Pipeline:** `without_lead_in` in Quran_Resources, `Code/Reciters/lead_in_row.py`, used by `check_times`, `check_timings.py`, `inspect_audio.py` and `timing_diagnosis.py`. The hash and the size in the evidence stay those of the published bytes.
- **App:** `AyahTimesParser.withoutLeadIn`, tested for the shape and for each refused one. The player needed no change: `AyahTimes.startOf(1)` is 0, so the opening is heard, and before the first start `ayahAt` names ayah 1.

## What is left

1. **Check the audio again, one voice at a time,** the smallest first (Abdulbasit, 449 MB). Each download needs the owner's yes. Into folders of its own, because `verify.py` stops on an evidence file that already exists with other content:

   ```sh
   uv run Code/Development/Assets/Reciters/verify.py \
     --snapshot Code/Development/Assets/Reciters/Sources/20261026 \
     --job Scratch/Audit/Lead_In/job --verified Scratch/Audit/Lead_In/verified --only mp3quran.53
   ```

   It resumes where it stopped and keeps one audio file at a time. Run it with `nice` in the background.

   **Done: Abdulbasit** (2026-12-01, three minutes): all 114 files and tables are the adopted ones, 112 pass, surahs 89 and 101 stay refused (*no match*). Taken in on 2026-12-02 (steps 2 and 3). Left: the other nine, 11.4 GB. **They wait (owner, 2026-12-01):** QUD's times come first, and only Al-Akdar and Almohana (1.3 GB) still need this rule ([ways to ayah times](../../Investigation/Audio_Timing/ways_To_Times.md#direction-owner-2026-12-01)).
2. **Take the verdicts in:** `Catalogue/repin.py --fresh Scratch/Audit/Lead_In/verified` shows per voice what would change; with `--write` it writes the evidence, the new hash in `selection.json` and [Current catalogue](current_Catalogue.md). It stops when a recording, a table or the verdict of a surah without a lead-in differs, and it keeps the order of the voices, because their marks depend on it. If MP3Quran changed a file since 2026-10-26, that is a finding to look at, not something to force.
3. **Rebuild:** `generateReciterCatalogue` shrinks each voice's `withoutTimes` by itself and brings the table's size and address into the catalogue line; `Catalogue/check_apk.py` checks the package.
4. **Look and listen** on one voice: "Listen from here" on an ayah, the marked ayah moving, "repeat each ayah". Then the counts (`timing_gaps.py`), the row in [Known reciter issues](known_Issues.md), the A2 line in the open features (`Descr/Features/Open/listening.md`), the comments that still name ten voices with one row too many (`Reciter.kt`, `ReciterWords.kt`, `ReciterWordsTest.kt`), and the entry in [Open issues](../../../Live_Working/open_Issues.md#deferred).

Options that were weighed and dropped: asking the source to remove the row (the letters wait while emails are on hold, and the table is the source's to publish); aligning the recordings ourselves with Whisper (heavy, on hold, and each time would have to be heard by the owner); trimming the row in the app without checking the audio again (nothing would be verified); skipping the pause gate for these voices (it is what keeps a wrong ayah from being shown).

## What must not happen

Dropping any row other than the lead-in, renumbering, shifting or stretching a table, relaxing the end or the pause limits to win more surahs, accepting a *no match* surah, guessing a time, aligning a recording without the owner's yes, and any download without the owner's yes (name, source, size). No Quran text or translation is read or written by any of this.

## Cost and risk

The size is the check: 1,130 recordings, 11.7 GB from `cdn.mp3quran.net` (8.5 GB without the three voices that did not pass the proof, but the gates then never get to say anything about their other surahs), plus 15 MB of tables. The risk that matters is a wrong ayah shown: the narrow shape, the unchanged gates, the hash pins and the tests above are what hold it back. The gain is follow-along, "Listen from here" and "repeat each ayah" for some of the best-known voices (Abdulbasit Abdulsamad and Al-Minshawi among them), up to the 1,130 recordings; the number that really passes is known after step 1.

## Open questions

- All ten voices (11.7 GB, each voice gets an honest answer) or the seven that passed the proof (8.5 GB). The recommendation is all ten.
- What is recited in the lead-in: one listen by the owner would tell. The rule does not depend on it, because the player already counts the opening as part of ayah 1.
- Whether MP3Quran confirms that row 0 is meant as a lead-in: a question for the letters, which wait (Quran_Resources, `Project_Manag/Docs/External/Permissions/`).

## Repeating the proof

Needs `ffmpeg`. Use a new empty folder outside the repository for each recording; `fetch` stops when the file or the table is not the one the evidence holds, and `discard` deletes everything of that recording.

```sh
uv run Code/Development/Assets/Reciters/Catalogue/timing_gaps.py --proof-set
uv run Code/Development/Assets/Reciters/timing_diagnosis.py fetch   --recording mp3quran.53 --surah 92 --cache DIR
uv run Code/Development/Assets/Reciters/timing_diagnosis.py explain --recording mp3quran.53 --surah 92 --cache DIR --without-lead-in
uv run Code/Development/Assets/Reciters/timing_diagnosis.py discard --recording mp3quran.53 --surah 92 --cache DIR
```

`explain --without-lead-in` stops with the numbers when the first row is not a lead-in. Read its pause lines against the controls and the shifted copies, as written in [Catalogue verification](catalogue_Verification.md#looking-at-one-rejected-surah).

## Where the pieces are

- Counting the causes and the proof set: `Code/Development/Assets/Reciters/Catalogue/timing_gaps.py`. The verdict per surah: `Code/Development/Assets/Reciters/inspect_audio.py`. Looking at one surah: `Code/Development/Assets/Reciters/timing_diagnosis.py`.
- The rule (Quran_Resources): `Code/Reciters/lead_in_row.py`. The count and order gate and the pause gate: `Code/fetch_mp3quran.py` (`check_times`) and `Code/check_timings.py` (`assess`, `MIN_BOUNDARIES`).
- The pins: `Code/Development/Assets/Reciters/Catalogue/selection.json`, `Catalogue/adopt.py`, `Catalogue/repin.py` and `buildSrc/src/main/kotlin/quran/build/GenerateReciterCatalogue.kt`.
- The app: `core/audio/timing/AyahTimesParser.kt` and `AyahTimes.kt`, `core/audio/streaming/StreamingAudioLibrary.kt` (a surah without accepted times fetches no table), `core/audio/Reciter.kt` (`startsAtAyah`), `core/download/kinds/SurahRecitationPacks.kt`.
- Why a surah plays whole, whatever the cause: [Known reciter issues](known_Issues.md#a-surah-that-plays-whole-with-no-ayah-shown).
