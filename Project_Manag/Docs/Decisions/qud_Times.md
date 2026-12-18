# Decision: QUD's ayah times in the app

**Owner, 2026-12-01: MP3Quran gives the audio, QUD gives the times wherever it has the same recording, and the app fetches them itself by a link.** This page holds how the app does that, what was chosen and why, and what a listener sees. Which voices fit and what was measured: [recitation sources](../Investigation/Recitation_Sources/linker_Recitation_Sources.md). QUD's conditions: Quran_Resources, `Project_Manag/Docs/External/Permissions/Granted/qud_Technologies.md`.

## How it works

1. **The choice is made once, by a script.** `Code/Development/Assets/Reciters/Qud/select_voices.py` reads QUD's newest release and writes `selection.json`: for each voice QUD's name of the recitation, a hash of the address of the recordings it timed, the surahs not taken and those with a reported fault. It holds no time of QUD's. Run it again when QUD publishes a release (`--folder <zips> --write`).
2. **The build** copies that into `Reciters` (`GenerateReciterCatalogue.kt`), so every surah of a voice has exactly one source: `Reciter.timesFrom` says the files, MP3Quran's list, QUD or none.
3. **The phone fetches** QUD's zip of the voice (0.02 to 1.3 MB) when the first surah of the voice is played or downloaded, and keeps it in `RecitationTimes/Qud/` of the app's own files, so a downloaded surah is followed offline (`core/audio/timing/qud/`).
4. **It is checked by being read:** name, schema, units, riwayah, the address of the recordings against our hash, every ayah once and in order. A file that fails is not kept, and a surah that fails says so and does not play with wrong marks. There is no hash of the file, because it is QUD's and changes with a release.

## The scripts

They lie in `Code/Development/Assets/Reciters/Qud/`, and QUD's zips they read stay in `Scratch/Audit/Qud/Zip/`. `qud_zip.py` reads a zip for all of them (catalog, times, the canonical rows, the ayat left out): a new script uses it rather than its own copy (2026-12-02). Sound is read and compared with the shared helpers of Quran_Resources (`Code/Sound/`).

- `select_voices.py`: which voices and surahs take QUD's times; writes `selection.json`, with the places that were heard (`HEARD`).
- `check_recitation.py`, `same_recording.py`, `start_offset.py`: whether a recitation of QUD fits our recording, by its rows, its lengths and its pauses.
- `listening_page.py`: a page for the owner's ear in Scratch. `--faulty Scratch/Audit/Qud/Zip --around 0` gives every ayah QUD left out in our voices, cut between its neighbours; one heard whole and right goes into `HEARD`.
- `list_reciters.py`, `match_addresses.py`: QUD's reciters against MP3Quran's.
- `word_check.py`: for each Arabic style, in how many ayat our text counts as many words as QUD's word times; prints counts only.

## Why a link to the newest release

| Option | Verdict |
| --- | --- |
| The phone fetches from QUD's release, newest version | **Chosen.** QUD allows it, no data of theirs lies with us, and `releases/latest/download/<name>.zip` never dies with an old release |
| The same with a version in the address | Dies when QUD takes that release down |
| Their `manifest.json` first, then the zip | A second request for what the name already tells |
| Converted lists in our git or on our hosting | Their license forbids it (6a) |
| Hugging Face | Wants an account of the reader |
| A relay of ours | No server of ours stands between the reader and a source |

## When the server does not answer

GitHub answers a release file with 500 now and then and serves it a moment later. **The app tries three times by itself, after 1 and 3 seconds, and only then shows "Try again"** (owner, 2026-12-01). **The listener is told** (owner, 2026-12-01): the player bar says "Trying again · 2 of 3" and "The server did not answer" with the light the app waits with, a download says the same in its line. Only a server fault or a lost connection is asked again; a missing file, a file that is not QUD's and the Wi-Fi rule are said at once.

## What the app shows

- **Credit** in the license's own words with a link to the license, at the top of the credits of the recitations, and "Ayah and word times by QUD Technologies" on the page of the reciter, under "The word that is recited lights up too."
- **A surah with a reported fault** is not taken from QUD and carries a note in the player, the simplest of the three ways QUD allows. It leaves the recitation as it is.
- **An ayah QUD left out that the owner heard** in our recording is taken from the end of the ayah before to the start of the one after (owner, 2026-12-01): `HEARD` in `select_voices.py` names the places, the build carries them as `QudVoice.heard`, the phone fills them from QUD's own times (`QudTimesParser`). Only places, never a time, are in git. A missing ayah nobody heard is never filled. Today: 4:92 of Maher Al-Muaiqly, and 11:7 of Al-Husary for the day his MP3Quran set is taken up.
- **Maher Al-Muaiqly is MP3Quran's set 102 since 2026-12-02** (owner, 2026-12-01): all 114 surahs with QUD's times, where the Islamic Network missed four ayat that came from EveryAyah. He keeps his place among the first voices and his name; a saved choice and his pictures carry the old id `ar.mahermuaiqly`, which `Reciters.currentId` reads as the new one. EveryAyah is no longer used.
- **The word that is recited lights up** (owner, 2026-12-02). QUD's zip also holds `word_timestamps.json` (a row per recited span with `[word, start, end]` for each word); the phone reads it with the ayah times (`QudWordsParser`, a small scanner of its own, because the file is about 1.7 MB) and the reader colours the word of the playing ayah (`WordLight`). A word stays lit until the next word starts, so a breath does not make it blink, and a reciter who goes back and recites words again lights them again. QUD counts the words of each ayah exactly as our Madani text does, the Bismillah of the first ayah left out (all 95 voices, every timed ayah), and as the Indo-Pak text with signs does except at 72:16 (`word_check.py`). **Where there are no word times, only the ayah is marked, never a word on a guess:** a voice without QUD's times, an ayah filled after a listen (4:92), a style whose word count differs for that ayah.
- **A feature on these times stays free for everyone, for good.**

## To know

- **A surah downloaded before counts as not complete** once it takes QUD's times: "Download" fetches the times and reuses the audio.
- **A surah whose times can no longer be read plays whole and says why** (owner, 2026-12-03): a newer release that no longer fits a surah, or QUD's file of a voice refused as a whole, is never hidden. The player sheet shows "The ayah times of ... could not be read, so it plays whole. What went wrong: ..." and the surah is heard from its start with no ayah marked (`PlaybackQueueBuilder`, `QudAudioLibrary`; a refused file is remembered until the next start). A chosen run of ayat needs the times, so it fails with the same words. A download of that surah still fails, because its pack carries the times.
- **The zip is not refreshed** while it is there, and it stays when the last surah of the voice is removed.
- **iOS is not wired** (no Mac).
