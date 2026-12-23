# The voices

*The readings the app offers, where they come from, what they lack, and how another one is added. The recordings of all other languages, makers and terms: Quran_Resources, `Project_Manag/Docs/External/Spoken_Translations/linker_Spoken_Translations.md`.*

## The three voices

| Language | Reader | Reads | Source | Cut |
| --- | --- | --- | --- | --- |
| English | Ibrahim Walk | Saheeh International (`en.sahih`) | Al Quran Cloud, `en.walk` (offered at 192, the files are 64 kbps) | a file per ayah |
| German | Shaykh Neil Bin Radhan (owner's choice, 2026-12-22) | Bubenheim & Elyas (`de.bubenheim`) | IslamHouse, 114 files; 2:283-286 from us | a file per surah, our ayah times |
| Urdu | Shamshad Ali Khan | Jalandhry (`ur.jalandhry`) | Al Quran Cloud, `ur.khan`, 64 kbps | a file per ayah |

They are streamed from the source through the same cache, pace and Wi-Fi rule as the recitations. Downloading them for listening without the internet is not built yet. The recordings are never changed. No levelling is done yet: over five surahs the three readings are about 7 dB quieter than Ahmad Al Nufais (integrated loudness -18.3 to -18.9 against -11.7 LUFS, a mono file counted as it plays on two speakers), and the four ayat we host 9 dB. Their peaks already touch full scale, so raising them needs a limiter ([open tasks](open_Tasks.md)). archive.org is never a source for the app: its terms allow access for scholarship and research only.

## What they lack

**Urdu 60:10** breaks off after a quarter of the ayah, at Al Quran Cloud and at EveryAyah alike. Half a meaning misleads, so the ayah is written as absent and only recited. Every other file of the two per-ayah voices is there and as long as its text asks for (`lengths.py`, 2026-12-22).

**German 15:40, 18:20, 18:26, 21:18, 23:45, 30:11 and 59:3** lack words inside the recording: a phrase was lost when it was cut (in 59:3 a single "not"). They are left out for the same reason. A second model heard them, no person yet. Worth telling the reader when we write to him: he may have whole recordings of them.

**German 2:283-286.** The published file of Al-Baqarah ends with ayah 282. The four ayat were found in the reader's own project files and joined unchanged, and we host them (Quran_Resources, `Project_Manag/Docs/Internal/Categories/hosted_Recitation.md`). They are about 5 dB quieter than the ayat before them, because his sound is not changed.

## Before another language is added

1. **Maker and terms** are read (Quran_Resources, the page of makers and licences there), and somebody who speaks the language has listened.
2. **All ayat are looked at:** that each file is there (`sizes.py`), that none is cut short (`lengths.py`), that no words are missing inside (`missing_words.py`), and that the reading fits the translation that is named. A recording may read another translation than the one on the page; the app then names it.
3. **A file per surah** needs ayah times first ([how](german_Ayah_Times.md)).
4. **In the code:** the voice in `TranslationVoices`, its host in `StreamSource.permitted` (of our own host only `/recitation/`), its provider in `DataProvider`, its list by `lists.py`. `SpokenListsTest` holds the list against the ayat of the Quran.

21 languages have a set with one file per ayah, so no voice made by software is needed to go on. Texts that a source publishes with its recordings would be a new source of translations, which is the owner's decision ([text boundary](../Decisions/quran_Text_Boundary.md)). Al Quran Cloud's limit of 70 requests in 7 seconds counts for these files too.
