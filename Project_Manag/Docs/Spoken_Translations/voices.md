# The voices

*The readings the app offers, where they come from, what they lack, and how another one is added. The recordings of all other languages, makers and terms: Quran_Resources, `Project_Manag/Docs/External/Spoken_Translations/linker_Spoken_Translations.md`.*

## The voices

| Language | Reader | Reads | Source | Cut |
| --- | --- | --- | --- | --- |
| English | not named (owner's choice over Ibrahim Walk, 2026-12-23) | Rowwad Translation Center (`en.rwwad`) | QuranEnc, `english_rwwad` | a file per ayah |
| Azerbaijani | not named | Ali Khan Musayev | QuranEnc, `azeri_musayev` | a file per ayah |
| Dutch | not named | Rowwad Translation Center | QuranEnc, `dutch_center` | a file per ayah |
| Filipino | not named | Rowwad Translation Center | QuranEnc, `tagalog_rwwad` | a file per ayah |
| French | Ali Ezzairy | Rachid Maach | QuranEnc, `french_rashid` | a file per ayah |
| Portuguese | not named | Helmi Nasr | QuranEnc, `portuguese_nasr` | a file per ayah |
| Assamese | not named | Rafiqul Islam Habibur-Rahman | QuranEnc, `assamese_rafeeq` | a file per ayah |
| Chinese | 马靖 | Muhammad Makeen, reviewed by Muhammad Suleiman | QuranEnc, `chinese_suliman` | a file per ayah |
| Persian | not named | Rowwad Translation Center | QuranEnc, `persian_ih` | a file per ayah |
| Sinhala | not named | Rowwad Translation Center | QuranEnc, `sinhalese_mahir` | a file per ayah |
| Somali | not named | Abdullah Hasan Yaqoub | QuranEnc, `somali_yacob` | a file per ayah |
| Tamil | not named | Omar Sharif, the abridged edition: only this one is read | QuranEnc, `tamil_omar_brief` | a file per ayah |
| Vietnamese | Mách Zên | Rowwad Translation Center | QuranEnc, `vietnamese_rwwad` | a file per ayah |
| German | Shaykh Neil Bin Radhan (owner's choice, 2026-12-22) | Bubenheim & Elyas (`de.bubenheim`) | IslamHouse, 114 files; 2:283-286 from us | a file per surah, our ayah times |
| Urdu | Shamshad Ali Khan | Jalandhry (`ur.jalandhry`) | Al Quran Cloud, `ur.khan`, 64 kbps | a file per ayah |

**A reader who is not named.** QuranEnc names hardly any of its readers. The app then goes by the maker of the translation, writes "read for QuranEnc.com" under it and says in the credits that the reader is not named. A name is never made up. The files of the Chinese and the Vietnamese reading name their reader, so the app does too, written as it stands there. In the Assamese, Sinhala and Somali files the name may be the translator's, so there nobody is named as the reader.

**A person or a computer (owner, 2026-12-23):** for a translation read aloud it makes no difference, the quality decides. So a reading is not left out, nor asked about first, only because a computer may have made it. This was said about the translations, not about the recitation of the Arabic.

**In the app before every ayah was heard by a person (owner, 2026-12-23):** "It's okay, even if there are some mistakes, because most of the work is already very good." An audio colleague has heard the doubtful ayat of all 15 languages; what they found stands in the records of missing ayat (below). Their long samples of Persian, Assamese, Tamil, Sinhala and Somali are still to be heard. Ayat already known to lack words stay out.

They are streamed from the source through the same cache, pace and Wi-Fi rule as the recitations. Downloading them for listening without the internet is not built yet. The recordings are never changed. In the player every voice is brought to [one loudness](../Descr/Features/Audio_Player/loudness.md); as recorded, the readings differ a lot from each other and from the recitations. archive.org is never a source for the app: its terms allow access for scholarship and research only.

## Ayat a reading lacks

**Which ayat, and what is missing in them, stands in one place:** Quran_Resources, `Code/Sound/Voice_Gaps/` (a record per voice, the overview in its `readme.md`). `lists.py` reads those records and writes such an ayah as absent. So a new find is one line there and a new run of the script, and the same way an ayah comes back that was heard to be whole. Two other places were weighed: a page of the app (the next app of ours would find it out again) and the source of the script (nobody looks there). `SpokenListsTest` names the absent ayat a second time on purpose: a list that loses an ayah by accident fails.

**What the app does with them** (owner, 2026-12-23: never a crash, and the listener is told):

| Case | What is heard | What is said |
| --- | --- | --- |
| Known to lack words | The Arabic, without the translation; the ayah is passed over where only the translation is heard | A line in the player names the ayah from the start of the surah |
| Not at its source any more, or changed there | The same, and what follows plays on | The same line, from the moment it is found |
| Nothing of a reading can be found, three ayat in a row, with only the translation heard | It stops | The message says that the recordings are not at their source |
| No internet | It stops, as with a recitation | The message says so, with "Try again" |

A notification of the phone was dropped: a missing translation is no reason to disturb somebody who listens. We learn of it when a reader writes to us ([report a mistake](../Contact/report_A_Mistake.md)) and by running `quranenc_files.py` again before a release; the app itself reports nothing.

**German 2:283-286.** The published file of Al-Baqarah ends with ayah 282. The four ayat were found in the reader's own project files and joined unchanged, and we host them (Quran_Resources, `Project_Manag/Docs/Internal/Categories/hosted_Recitation.md`). They are about 5 dB quieter than the ayat before them, because his sound is not changed.

## Before another language is added

1. **Maker and terms** are read (Quran_Resources, the page of makers and licences there), and somebody who speaks the language has listened.
2. **All ayat are looked at:** that each file is there (`sizes.py`), that none is cut short (`lengths.py`), that no words are missing inside (`missing_words.py`, for QuranEnc `quranenc_files.py` and `short_ayat.py`), that no file carries the ayah beside its own (`shifted_files.py`; in Chinese eleven in a row did), and that the reading fits the translation that is named. A recording may read another translation than the one on the page; the app then names it.
3. **What was found** is written as the record of the voice in Voice_Gaps, also when nothing was: without a record `lists.py` stops.
4. **A file per surah** needs ayah times first ([how](german_Ayah_Times.md)).
5. **In the code:** the voice in `TranslationVoices`, its host in `StreamSource.permitted` (of our own host only `/recitation/`), its provider in `DataProvider`, its list by `lists.py`. `SpokenListsTest` holds the list against the ayat of the Quran.

21 languages have a set with one file per ayah, so no voice made by software is needed to go on. Texts that a source publishes with its recordings would be a new source of translations, which is the owner's decision ([text boundary](../Decisions/quran_Text_Boundary.md)). Al Quran Cloud's limit of 70 requests in 7 seconds counts for these files too.
