# Alignment models and tools

Models that are given the known ayat, or only the sound, and say where something sits in time. Read 2026-11-30, none run here. What has a page in Quran_Resources (`Project_Manag/Docs/External/Providers/`) is only named here; its terms are there. What is not helpful: [set aside](set_Aside.md).

## Tools and finished times

| Tool | In, out | Where it runs, license | Verdict |
| --- | --- | --- | --- |
| **quran-word-align** (Voltaro Studio) | A surah, a part, a juz or one file per ayah in; ayah and word times with a confidence out; seven riwayat; follows repeats. **Also finished times of 139 MP3Quran recitations** | Our laptop without a graphics card, 19 MB model; MIT, times CC BY 4.0. Page: `Recitations/quran_Word_Align.md` | **First look** |
| **Quranic Universal Audio and Aligner** (QUD) | Published ayah, word and letter times; the aligner is their service | The recording is sent to them; own license. Page: `qud_Technologies.md` | **Keep**, asked, answer open |
| **munajjam** (Itqan community, `github.com/Itqan-community/munajjam`, v0.1.0 of 2026-03-08) | A surah recording in, start and end of each ayah out, with drift correction and a confidence | Our machine, in a container on the processor; MIT, uses Tarteel's Whisper (Apache-2.0). Ayat only, no words | **Keep**: the second way by an independent method |
| **tadabur-cropper** | Surah recording in, start and end of each ayah out, unsure places marked | Our machine; code MIT, models CC BY-NC. Page: `tadabur.md` | **Keep**, after the two above |
| **tadabur-align** | One ayah file in, word times out | As above | **Keep** |
| `quranlab/quran-audio` (Hugging Face, August 2026; **not** Quran Lab) | Finished word times for 44 EveryAyah recitations with one file per ayah: 33 of its own, 11 from quran-align | CC BY 4.0. Made with a general Arabic model, about 1% faulty by its own words | **Keep** as a witness for ayah files |

## Models

| Model | What it gives | License | Verdict |
| --- | --- | --- | --- |
| **`Abdou/quran-asr-tiny`** | The letters of a recitation; the model inside quran-word-align. 16 million values, 19 MB. Open points of its training and measuring: page of quran-word-align | MIT | **First look**, through quran-word-align |
| **`obadx/recitation-segmenter-v2`** | Where the reciter stops (waqf), to 20 ms, recordings of any length; 99.6% F1 by its maker. 580 million values, "about 3 GB of GPU memory". Counts a sakt (a pause without breath) as a stop. Library: `github.com/obadx/recitations-segmenter` (MIT) | MIT | **First look** for stops; also used to make Tadabur |
| **`Quran-Lab/mfa-quran-hafs`** | The time of every sound and word of **one ayah file** with its text, for the Montreal Forced Aligner, on the processor. Cannot cut a surah into ayat; weak at pauses inside an ayah | Apache-2.0. Page: `Speech/quran_Lab.md` | **Keep**: an independent check of word times |
| `obadx/muaalem-model-v3_2` | The sounds of a recitation with tajweed marks, made for correcting learners; could place known sounds in time. 606 million values | MIT | **Keep**, not needed now |
| `FaisaI/tadabur-embedding` | Sound fingerprints; the part under tadabur-align and tadabur-cropper. Could tell voices apart | CC BY-NC 4.0 | **Keep** |

QUD runs a public benchmark of aligners with human-verified recordings (`align-bench.qud.dev`, CC BY 4.0 as labelled). On 2026-11-30 its only entries were its own aligner (99.2% of words, repeats found 89.5%), so it does not compare the others yet. Whether using the benchmark touches the license of their data is to be read first.

## Two ways beside each other

No maker has an exact reference, so one method cannot prove its own times. For our recordings: quran-word-align gives the times, a second method of another kind (munajjam, the stops of recitation-segmenter-v2, our own pause check) is the witness, and only the places where they differ are heard closely, beside samples of the rest. All of these are free and none is on the "never compare" list ([rules](linker_Models.md)). Our GPU has 2 GB ([LFM3 comparison](../liquid_Lfm3.md)), so larger models would run on the processor; their speed there is not measured.
