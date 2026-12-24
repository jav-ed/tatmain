# The same recording or not

**For 22 of our 91 voices QUD does not name the MP3Quran files that we play. For 11 of them it is the same recording all the same, but the same recording is not yet the same file:** for six QUD's times fit, for three they fit in some surahs (Al-Dosari, Soufi, Kamel), and for two they come too early (Abdulbasit, Ahmed Amer: MP3Quran's files open differently). Measured on the sound of 15 to 31 surahs of each voice (2026-12-01, QUD v5.1.0) and, on 14 clips, heard by the owner.

## How

1. **The length of every surah.** Our evidence holds the length of each MP3Quran file. QUD's times say when the last ayah ends. The difference is the rest of the file. On the same recording the rest is short in nearly every surah and does not grow. If it grows evenly with the length, it is the same recitation at another speed. If it goes its own way, it is another recording.
2. **A control.** Two voices whose file addresses are the same on both sides (Alqarafi, Al-Minshawi): all 114 surahs end alike, the drift is 0.07% and 0.12%. So this is what "the same" looks like.
3. **The file sizes,** asked from the servers (no download).
4. **The start, on the sound.** The lengths see the end only: a copy with a longer opening ends alike. So QUD's ends of ayat are moved over the sound of our file from -15 to +15 s until they sit on its pauses, for the whole surah and for its parts. 15 surahs of each voice and more where something stood out. The two control voices sit between 0.0 and -0.3 s in all 30 surahs, which is what a right fit looks like.

`Code/Development/Assets/Reciters/Qud/same_recording.py` does the first three, `start_offset.py` the fourth (it downloads into `Scratch/Audit/Qud/Audio`, 2.9 GB held there for now, and may be deleted at any time). `same_recording.py` downloads nothing; the zips with the times (0.6 MB each) are fetched from QUD's release first.

## Result

| Voice | QUD's file lies at | Surahs that end alike | Drift | Today with MP3Quran's times | Verdict |
| --- | --- | ---: | ---: | ---: | --- |
| Ali Hajjaj Alsouasi | QuranicAudio | 114 | 0.00% | 0 | **fits**: same size but for about 1.5 KB, no shift |
| Akram Alalaqmi | QuranicAudio | 114 | 0.00% | 0 | **fits**, the same |
| Ahmad Nauina | QuranicAudio | 114 | 0.00% | 0 | **fits**, the same |
| Abdullah Basfer | QuranicAudio | 113 (not 14) | 0.06% | 2 | **fits**: nearly the same size, no shift but for 14 |
| Abdulbasit Abdulsamad | Tarteel | 114 | 0.02% | 0 | **same, shifted by 3.5 to 9 s**, in every surah its own |
| Abdullah Kamel | Way2Quran | 113 (not 113) | 0.00% | 0 | **fits in 21 surahs**, shifted by 3.4 s in the others (below); known issues at QUD |
| Wadeea Al-Yamani | TvQuran | 114 | 0.03% | 112 | **fits**: no shift in 24 surahs, the longer rest is silence at the end |
| Abdulrasheed Soufi | QuranicAudio | 111 (not 5, 9, 21) | 0.05% | 112 | **fits in the shorter surahs**, drifts in the long ones (below) |
| Yousef Bin Noah Ahmad | TvQuran | 111 (not 3, 4, 114) | 0.00% | 110 | **fits** but for 1, 3, 4, 114: no shift; known issues at QUD |
| Ahmed Amer | TvQuran | 112 (not 2, 29) | 0.10% | 113 | **same, shifted by 1 to 3 s**, uneven even inside a surah |
| Yasser Al-Dosari | Tarteel | 110 (not 8, 9, 49, 50) | 0.11% | 95 | **fits from 79 on**, 2 to 78 come 3 to 7 s too early (below) |
| Mohammed Ayyub | Google Drive | 103 | 0.58% | 106 | other speed |
| Ibrahim Al-Akdar | Google Drive | 102 | 0.58% | 2 | other speed |
| Khalid Almohana | Google Drive | 56 | 0.91% | 1 | other speed |
| Khalifa Altunaiji | Tarteel | 68 | 0.67% | 114 | other speed |
| Mohammad Abdullkarem | QuranicAudio | 76 | uneven | 112 | another recording, or another cut |
| Abdullah Al-Mattrod | QuranicAudio | 64 | uneven | 114 | another recording, or another cut |
| Bandar Balilah | QuranicAudio | 16 | no match | 114 | another recording |
| Abdullah Albuajan | YouTube (2025) | 14 | no match | 108 | another recording |
| Majed Al-Zamil | YouTube | 3 | no match | 104 | another recording |
| Hasan Saleh | Way2Quran | 5 | no match | 49 | another recording |
| Ahmad Deban | nothing for Hafs | | | 110 | |

A surah that does not end alike is not used with QUD's times.

## Islamic Network against MP3Quran

Whether a voice that both have is one recording, on the sound: every ayah file of the Islamic Network is looked for inside MP3Quran's surah file (`Code/Development/Assets/Reciters/ayah_files_vs_surah.py`, downloads into Scratch; its decoding and matching are the shared sound helpers in Quran_Resources, `Code/Sound/`). The same recording finds each ayah with a match near 1, in order. Checked 2026-12-02 on surahs 1, 103 and 112:

| Voice | Islamic Network | MP3Quran | Match | Verdict |
| --- | --- | --- | ---: | --- |
| Al-Husary (control) | `ar.husary`, 64 kbps | set 118, 133 kbps | 0.89 to 0.98 | **the same recording** |
| Abdulbasit Abdulsamad | `ar.abdulsamad`, 64 kbps, about twice as long | set 53, 32 kbps | under 0.2 | another recording |
| Ibrahim Al-Akdar | `ar.ibrahimakhbar`, 32 kbps only | set 1, about 50 kbps | under 0.5 | another recording |
| Abdullah Basfer | `ar.abdullahbasfar`, 32, 64 or 192 kbps | set 60, about 130 kbps | under 0.2 | another recording |

So a voice of one site cannot stand in for the other's: each is its own recording, with its own times.

## Why QUD took another file

**QUD answered on 2026-12-03** ([issue 359](https://github.com/QUD-Technologies/quranic-universal-audio/issues/359)): a second copy of the same recording is usually not timed again, because its times can be mapped from the first. Another recording of the same reciter, or one at another pace, may be requested, if it is complete and without major faults. What can be seen besides:

- **It is the same recording, and QUD timed one copy of it** (the 11 voices). Its own notes say that copies of one recording at several sites belong together, and that it knows far more recordings than it has timed. So MP3Quran was not refused, another copy was timed.
- **The other copy is sometimes better:** Abdulbasit has 32 kbps at MP3Quran and 128 kbps at Tarteel. Sometimes it is worse: Ahmed Amer has up to 320 at MP3Quran and 64 at TvQuran.
- **It is another recording** (6 voices): a newer one (Al-Buaijan 2025 on YouTube), or simply another.
- **The speed differs** (4 voices, three of them from Google Drive): someone may have corrected the speed of an old recording. Not proved.

## The start of the file

| Voice | Surahs on the sound | What was found |
| --- | ---: | --- |
| Alalaqmi, Basfer, Alsouasi, Nauina, Noah Ahmad | 15 each | no shift anywhere (at most 0.5 s, where the pauses are long) |
| Al-Yamani | 24 | no shift anywhere, also where up to 8 s are left at the end |
| Soufi | 27 | starts right, then MP3Quran's file grows slowly longer: +0.5 to +1.2 s at the end of most long surahs, +1.8 s at the end of 3 and 4. 5, 9 and 21 differ inside |
| Al-Dosari | 29 | no shift in 79 to 114 (15 judged, the others are too short); +3.1 s in most of 2 to 78, +3.7 in some, +7.1 in 15 and 78; 8, 9, 49 and 50 are not the same recording (49 and 50 by their length) |
| Kamel | 31 | no shift in 4, 9, 12, 23, 24, 26, 27, 31, 32, 35, 50, 56, 58, 70, 74, 75, 76, 82, 89 (1 and 112 too by their length); +3.4 s in the 11 others judged, whose rest of 3.2 to 4 s the remaining ones share; 54 is cut in its second half |
| Abdulbasit | 15 | +3.7 to +4.9 s, +8.2 s in 20 and +9.1 s in 78; one value for a whole surah |
| Ahmed Amer | 15 | +1 to +3.5 s, none in 79, and it changes inside 15, 26 and 70 |

- **The rest tells the shift without any sound.** Where the rest between QUD's last ayah and the end of our file is from 0 to 1 s, every surah we judged starts right (Ahmed Amer's 70 is uneven inside all the same); where the opening is longer, the rest is at least as long. A long rest alone proves nothing (Al-Yamani: silence at the end).
- **What the extra seconds are (heard by the owner, 2026-12-01).** Al-Dosari's 70 opens with the basmala and 78 with the isti'adha and the basmala; Tarteel's copy starts almost at once with ayah 1. Abdulbasit's 85 opens with the basmala, which Tarteel's copy lacks. Kamel's 85 opens with the isti'adha and the basmala, Way2Quran's copy has one phrase only. Ahmed Amer's 85 opens with silence and then the basmala. So the recordings are the same, the files are cut differently at the front.
- **Single ayat cut at QUD's times (heard by the owner, 2026-12-01).** Right at both ends: Al-Yamani 70:40, Soufi 85:12, Noah Ahmad 70:40, Basfer 85:11, Al-Dosari 85:11, Kamel 70:40. **Right too after the measured shift:** Kamel 85:11 moved by 3.4 s, Al-Dosari 70:40 moved by 3.3 s. **Wrong: Soufi 3:190** comes too early, the last word of the ayah before is heard. So the drift in long surahs can be heard, and Soufi keeps MP3Quran's own times there. One ayah of a voice is a sample, not a review of the whole voice.

## Still to be checked

- **A shifted voice is not used with QUD's times as they are.** Our own rule for times is that nothing is moved or stretched; whether a shift that is the same for a whole surah and measured on its sound may be allowed is the owner's decision. Each surah may have its own. QUD will probably not time the MP3Quran files; it calls mapping the way for a second copy (above).
- **Only Kamel needs it** (93 surahs): Abdulbasit, Ahmed Amer, Soufi and Al-Dosari have MP3Quran's own times, 112 (after the extra first row), 113, 112 and 95 of 114. Al-Dosari's missing ones that fit are 9.
- **A hearing** of one ayah each of Alsouasi, Alalaqmi and Nauina: [to hear](../../../Live_Working/Owner_Checks/to_Hear.md).
- Whether the same holds for a later release of QUD: run the script again.
