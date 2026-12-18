# Set aside: not helpful to us

Models, tools and data that were looked at and are not followed, with the reason, so that nobody looks at them again without a new one. Read 2026-11-30. Set aside is about **our** use (times for recordings, no cost, a public free app), not about the work of their makers.

| What | Reason | Instead |
| --- | --- | --- |
| **quran-align** (`github.com/cpfair/quran-align`, 2016) | **Too old**, cannot be run on new audio, repeats never marked. Its finished times stay only as a second witness for five voices. Page: Quran_Resources, `Project_Manag/Docs/External/Providers/Recitations/quran_Align.md` | quran-word-align |
| Plain Whisper large-v3-turbo, Liquid LFM3-Audio | **Tried here**, not tuned on recitation ([first pilot](../linker_Audio_Timing.md), [LFM3](../liquid_Lfm3.md)) | quran-asr-tiny |
| `IJyad/whisper-large-v3-Tarteel` | **Too inexact:** about 48% by its own page, at 1.54 billion values | Tarteel Base |
| `tarteel-ai/whisper-tiny-ar-quran` (2022) | **Replaced:** its point was to be small, and 19 MB with fewer errors exists now | quran-asr-tiny |
| `MostafaAhmed98/Conformer-CTC-Arabic-ASR`, `jonatasgrosman/wav2vec2-large-xlsr-53-arabic`, MMS recognition | **General Arabic, not recitation.** The last two had 57% and 51% wrong words in the Tadabur paper | quran-asr-tiny |
| `MahmoudAshraf/mms-300m-1130-forced-aligner` | General and CC BY-NC | quran-word-align, MFA Quran Hafs |
| `TBOGamer22/wav2vec2-quran-phonetics` | Learned from single words, not from recitation | muaalem |
| `FaisaI/tadabur-Whisper-Small`, `rakansuliman/tadabur-whisper-medium` (a student's) | **License:** CC BY-NC and research only, while free ones do the same job. The larger ones that are announced are looked at when they come | quran-asr-tiny, Tarteel Base |
| **Real-Time-Quran-recitation-tracker** (`github.com/yayaiu6/Real-Time-Quran-recitation-tracker-System`, MIT) | **No times of recordings.** Follows a live voice through a server: the audio goes to a cloud service, or to a general Arabic model; skips found in 80 to 90% by its own words | Tilawa 2, TajweedFormer |
| **AyahTracker, "Ayah Live"** (`github.com/ahrusasim-web/AyahTracker`) | **No times of recordings.** Finds the ayah of a live prayer on the phone, well measured, but its model is Quran Lab's and protected, and no license file was found. Worth reading for how it finds the place again after a jump | Tilawa 2 |
| **Quran Timing Helper** (`gitea.com/quraniio/quran-timing-helper`) | **License and size:** what it makes may only be used in products that are wholly free and have no paid part at all, about 10 GB of models, and its default model is the one with 48% | quran-word-align |
| QuranReciteToText, Zipformer Quran 3 and 3.2, earlier Tilawa models, `Muno459/fastconformer-quran` | **License:** Quran Lab's protected family, or its terms not clear. Page: Quran_Resources, `Project_Manag/Docs/External/Providers/Speech/quran_Lab.md` | quran-word-align |
| `BXR7/HybridQuranAligner-` | A copy of munajjam with an experiment that needs a Quran Lab model | munajjam |
| `baklarrrr/quran-timings`, `spa5k/quran-timings-api` | **No license** | quran-word-align |
| `its3li/quran-word-timings` (CC0) | One reciter (Al-Luhaidan) only | quran-word-align |
| `anassaiyed/quran_timing_files`, `Mushaf-Learning/quran-audio`, `NightPrinceY/alignment_quran_recitation`, `enver/tajweedsst` | Need the ayah files already, hold no new times, judge learners, or are empty | |
| WhisperX | General: Whisper, then a general alignment model; Tadabur's makers name it as the cause of their imprecise word times | quran-word-align |
| Conversions of the Tarteel models (ONNX, faster-whisper) | No new model | |
