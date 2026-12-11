# Inserted openings

Some surah files open with an A'udhu Billah or a Bismillah that is a separate recording, joined in front of the recitation: another session, sometimes another voice, louder or darker than what follows. The owner hears it at once and dislikes it (2026-12-07, Ahmad Al Nufais, surahs 2 and 36). The script `Code/Development/Assets/Reciters/Audio_Issues/opening_check.py` finds such openings in the sound, without listening to every file. It is proven on one voice; the others are open.

## How it is found

Two signs, both measured on the first 40 seconds of each surah file:

1. **An edit.** Where two files were joined there is digital silence: the level falls 60 to 115 dB under the voice. A reciter's own pause in a room never does, because reverb fills it: Nufais's pauses fall 12 to 45 dB. A pause is the level 15 dB under the voice for at least 0.25 s, in steps of 50 ms; an edit is a pause that reaches 50 dB under it.
2. **A jump across it.** The loudness (EBU R128) and the tone (the 2 to 5 kHz band against the whole, where a voice's clarity lies) of the part before the pause against the 30 seconds after it. 2 dB of loudness or 3 dB of tone counts as different.

The script names each surah by kind, strongest first:

| Kind | Meaning |
| --- | --- |
| edit, sounds different | joined in front, and it sounds different: the case the owner hears |
| edit, sounds alike | joined in front, but loudness and tone match |
| jump only | no edit, only a change: most likely the reciter's own between ayat |

For the app the end of the inserted part matters, so when an A'udhu Billah and a Bismillah are both inserted, the last of their pauses is reported (Nufais 2: 3.6 s and 7.0 s, the surah begins at 8.4 s).

Only the first 3 MB of each file is downloaded (about 2.5 minutes), so it has no size or SHA-256 to compare with the evidence and nothing found here is adopted on its own: it says where to listen.

## Ahmad Al Nufais (MP3Quran `ahmad-nufais/r1`), 2026-12-07

All 114 surahs, the openings at most 340 MB together:

| Kind | Surahs |
| --- | --- |
| edit, sounds different (17) | 2, 7, 10, 11, 14, 16, 19, 24, 25, 27, 28, 31, 34, 36, 54, 61, 77 |
| edit, sounds alike (1) | 68 |
| jump only (58) | the rest of the flagged; the table lists them |

Sixteen of the eighteen edits fall between 8.75 and 9.05 seconds, all in digital silence, and the part before them is darker by 2 to 8 dB (louder by up to 6 dB in most). That is one opening of about 9 seconds placed in front of many surahs. Surah 2 carries a 7-second one; surah 61 an edit at 3.2 s with a 9 dB loudness drop and the same tone, which is another case. Surah 68 has the same 9-second edit but measures alike, so it may be the same opening, there by chance close to the recitation.

Heard by the owner: 2 and 36 (inserted, sounds different). Not heard yet: the other fifteen with an edit, 68, and any of the "jump only" ones; a few of those settle whether "jump only" can be ignored.

The 58 "jump only" have no edit. Before the edit was a sign of its own, 75 surahs were flagged on the jump alone; their openings varied from 3 to 35 seconds and from -22 to -9 LUFS, and the jumps went both ways, unlike one inserted recording.

## What it cannot see

- An inserted opening joined without digital silence (cross-faded, or with room noise added) shows no edit; it would land in "jump only" or nowhere.
- An inserted part that matches loudness and tone shows as "edit, sounds alike"; only the ear tells another voice.
- A surah recited in one flow without a pause in its first seconds has nothing to compare across (Nufais 1 and 112 were close: their pauses fall only 12 to 15 dB).
- The thresholds (15 dB pause, 50 dB edit, 2 dB loudness, 3 dB tone) were set on one voice.

## Related

- The ten MP3Quran voices whose timing tables begin with a lead-in row numbered 0 ([Timing tables with a lead-in row](../../Assets/Reciters/timing_Lead_In_Row.md)): the lead-in may be the same kind of inserted opening; nobody has listened to what it holds. The script can measure it in the sound for any voice.
- What the app could do with the result, without changing a file: begin playback after the reported pause, give the opening its own gain, or play the reciter's own Bismillah. Not decided.
