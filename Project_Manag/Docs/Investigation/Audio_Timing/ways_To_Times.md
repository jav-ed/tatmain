# The ways to ayah times, in order

*Where the times of a recitation come from, and which way is tried first (owner, 2026-11-30): **reuse times somebody already publishes, then ask a service to make them, and make them ourselves only for what is left. No way is closed.** Read it before taking up the missing times; the Whisper work stays on hold.*

Three different things that are easily mixed up:

| | What it is | Who does the work | Examples |
| --- | --- | --- | --- |
| **Times** | A finished list: ayah 5 begins at 0:31 | Nobody, it is there | MP3Quran, QUD, the quran-word-align dataset |
| **A service** | Somebody makes the times for a recitation | They do | QUD (request a recitation, or its aligner) |
| **A model or tool** | Software that finds the times in a recording | We do, and we check all of it | The quran-word-align program, munajjam ([Models](Models/linker_Models.md)) |

A model that recognises more words exactly does not by itself give better times: the Arabic is known, only the place in the recording is looked for. So a comparison of recognition errors does not decide between these ways.

## Direction (owner, 2026-12-01)

**MP3Quran gives the audio, QUD gives the times wherever it has the same recording.** They keep working on them, say which ayat are faulty, and give word times. The recordings we are not sure about are not downloaded for it: QUD checks the recordings, and we look at what fits from what we already know of them.

- A voice moves to QUD when QUD's address of each recording is ours and the times pass `Code/Development/Assets/Reciters/Qud/check_recitation.py` (counts and order, against the lengths in our evidence, no audio). The voices without times come first. Until then MP3Quran's accepted times stay.
- **MP3Quran's times stay as the fallback** for the voices and surahs that QUD's times do not fit, and if QUD ever ends. For 77 voices MP3Quran's audio and QUD's times go together, eight of them although QUD names another site ([recitation sources](../Recitation_Sources/linker_Recitation_Sources.md)). **QUD's times are preferred.**
- **The app names QUD clearly**, with its credit and a link to its license, next to the times it gave. A surah with a fault that QUD reports carries a note in the player ([how it is built](../../Decisions/qud_Times.md)). The reader can report a wrong time to us, and to QUD directly in its GitHub issues; what comes to us goes to QUD.
- **Reciters whom MP3Quran does not have** (43 by name at QUD, most at Way2Quran): where they lie, why QUD uses several sites, and what each site allows is on the QUD page. Way2Quran allows streaming only, without a download or a change, so it needs their yes first.
- **First trial: Abdullah Alqarafi** (2026-12-01). 114 of 114 addresses are ours, every ayah once and in order, no overlap, no time after the end of a recording, 34 repeated ayat. It was not listened to.

## The order

1. **Published times of the recording's own provider.** MP3Quran's, in use today. Ten voices only fail on a lead-in row ([lead-in row](../../Assets/Reciters/timing_Lead_In_Row.md): the rule is built, their audio is to be checked again).
2. **Published times of others.** For each voice, the source that has the same recording:
   - **QUD**: ayah, word and letter times, repeats followed, partly reviewed by people. 11 of our 16 voices without times by name and site, and 1,739 of the 2,761 surah recordings without times (63%, an upper limit, table on the QUD page). **QUD said yes on 2026-12-01, within its license** (Quran_Resources, `Project_Manag/Docs/External/Permissions/Granted/qud_Technologies.md`: every condition and what it means for the app).
   - **quran-word-align dataset**: CC BY 4.0, all ten lead-in voices by name, 6 of the 16. Two points of its model are open.
   - **Together they name 15 of the 16 at MP3Quran**; only Abdullah Kamel is left, whom QUD has from another site (Known issues). Which voice is where: the table on the QUD page and the list on the quran-word-align page.
3. **Ask a service.** For a voice nobody has, QUD takes requests for a recitation, and it lists far more reciters (1,215) than it has timed. This is the way for lesser-known reciters before any tool of our own. Asking costs nothing. The first to ask for, once its license is accepted: Abdullah Kamel's MP3Quran recording, the only one of the ten voices without a list that it has from another site alone.
4. **Make them ourselves.** For what is left, or when a service says no, stops or changes its terms: the quran-word-align program first, then the others in [Models](Models/linker_Models.md).

Whatever the way, the app shows a time only after our own checks against the recording and a hearing ([reviewed ayah timing](../../Setup/reviewed_Ayah_Timing.md)), and a surah without such times plays whole.

## When a time is wrong

| Source | Where to report |
| --- | --- |
| QUD | An issue in `github.com/QUD-Technologies/quranic-universal-audio`; its README invites them and reports are answered. Or correct it in its editor, after signing in with Hugging Face |
| quran-word-align | An issue in `github.com/voltarostudio/quran-word-align`; none were read there yet |
| MP3Quran | Its contact page (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`) |

**An issue is made by the agent with `gh`** (owner, 2026-11-30), a fault or a request for a recitation alike. It goes out as `jav-ed`. Before writing, read the `muslim-voice` and `inshallah` skills; look through the open and closed issues first, so nothing is asked twice. Show the whole text in the chat; an issue is public, so **each one leaves only on the owner's yes** to that text. Then its line goes into letters (Quran_Resources, `Project_Manag/Docs/External/Communication/linker_Communication.md`).

An issue says what was heard in the recording (recitation, surah, ayah, the second), not what another list says. A correction given to QUD becomes part of its data, and its license lets it keep it (section 13). Until a fix is published, that surah plays whole.

## Is the missing timing solved?

**Very likely on paper, not proved.** What still stands between us and the times:

- That their recordings are the same as ours, for each voice: source address and size.
- Five of its 11 matching voices are labelled "Known issues": some ayat have no times, and such a recitation needs a note at playback.
- Our checks and a hearing.

## Keeping every door open

- **Do not check a list of ours against QUD's times or with a Quran Lab model** before it is cleared: it is not forbidden, but QUD's license would then reach our list, which is to be open source (the QUD permission page has the question that is open). Each recording carries one source, and its times are checked against the sound.
- **Keep the name of the source and its version with every list**, so that one source can be taken out or replaced without touching the others.
- **The app's own times format stays independent of any source**, and a source is never the only way for a feature.
- **Do not host QUD's times or put any of its data into git**, its license forbids it; CC BY times may be hosted.
- Letters, requests and issues are kept with their state (letters (Quran_Resources, `Project_Manag/Docs/External/Communication/linker_Communication.md`)).

## To continue from here

1. The fetching is built for all voices that fit; a hearing on a phone is still to come. The addresses of all voices were compared (`Code/Development/Assets/Reciters/Qud/match_addresses.py`, the result is on the QUD page); run it again on a new release. The license is accepted, its conditions: Quran_Resources, `Project_Manag/Docs/External/Permissions/Granted/qud_Technologies.md`.
2. For each of the 16 voices: which source holds its recording, by address and size.
3. One voice first, checked and heard; then the rest.
4. What no source holds: request at QUD, then our own tool.

Pages: QUD, quran-word-align, MP3Quran (Quran_Resources, `Project_Manag/Docs/External/Providers/`: `Recitations/qud_Technologies.md`, `Recitations/quran_Word_Align.md`, `Recitations/mp3quran_Net.md`).
