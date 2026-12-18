# Models for timing a recitation

*The models and tools that could inshallah give us the times of ayat and words for a recording that has none (owner, 2026-11-30). Each one carries a verdict, so only the useful ones need to be looked at. Read from the makers' own pages on 2026-11-30: **nothing on it was downloaded or run here**, except the two we tried before (below). Read it before looking for a model or trying one.*

Two kinds of model, and for us the second matters more, because the Arabic is known and never comes from a model:

- **Recognition** writes down what it hears. Its words are only a rough anchor to find the ayat; they are never shown and never become Quran text ([boundary](../../../Decisions/quran_Text_Boundary.md)).
- **Alignment** is given the known ayat and finds where each word sits, or only finds where the reciter stops.

## Pages

- [Alignment](alignment.md): finished tools that give ayah or word times, and the single models (aligners, a finder of stops, models that hear sounds). The first page to open.
- [Recognition](recognition.md): models that write down a recitation, as rough anchors, models that follow a live voice, and the larger Tadabur models announced for later.
- [Set aside](set_Aside.md): what is not helpful to us, each with its reason (too old, replaced by something free and better, too inexact, a license that does not fit, nothing about times), so it is not looked at again.

**First published times, then a service, then a model:** [the ways to ayah times](../ways_To_Times.md) holds the order (owner, 2026-11-30). This folder is about the last step only.

## First choices among tools and models

| Job | First look | Then |
| --- | --- | --- |
| **Ayah times of a surah recording** | **quran-word-align**, the program. Free, runs on our laptop, from 2026 | munajjam, tadabur-cropper |
| **Word times of one ayah file** | **quran-word-align** (takes one file per ayah) | MFA Quran Hafs |
| Where the reciter stops | recitation-segmenter-v2 | |
| Rough anchors by recognition | quran-asr-tiny | Tarteel Base, naazimsnh02 turbo |

**The verdicts:** *First look* try it first. *Keep* a good second way or a witness. *Set aside* not helpful, reason given. A verdict is a reading, not a measurement: only a run on recordings of ours shows which is best.

## Tried here before

Plain Whisper large-v3-turbo on Cloudflare (18 of 19 anchors in the first pilot) and Liquid LFM3-Audio (at best 11 of 19): the pages beside this folder. No model **tuned on recitation** has been tried yet.

## Rules that stay

- The work is on hold (owner, 2026-10-29); a list is not a go-ahead. A download or a run needs the owner's yes.
- Every time a model makes is checked against the recording and heard before the app uses it ([reviewed ayah timing](../../../Setup/reviewed_Ayah_Timing.md)).
- **License of the model and license of what it makes are two questions.** With CC BY-NC models, ask the maker whether the times may go into a public app.
- **Two families are not used to judge or check our own times until cleared:** QUD's data and Quran Lab's No-Profit models reach what is compared with them. Their terms: QUD and Quran Lab pages (Quran_Resources, `Project_Manag/Docs/External/Providers/`).
- Riwayah: all are for Hafs unless it says otherwise.
