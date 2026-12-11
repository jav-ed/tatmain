# Brand: honoring the words of Ar-Rahman

*The words of Ar-Rahman stand at the highest place in this app, and honoring them is mandatory (owner, 2026-11-02). Every sentence, comment and doc that names the Quran is written with that love and respect. This page is the rule and how to apply it; the rest of the voice is in [voice](voice.md) and the natural words in [natural voice](natural_Voice.md).*

## The spirit

The Quran is not content, data or a file. It is the speech of Ar-Rahman, and we are guests carrying it to the reader. So our own words around it are written with feeling and with reverence, in the language of someone who loves Allah. We may say Ar-Rahman, Ar-Raheem, Al-Ali, Al-Hakeem or any of His most beautiful names: they all belong to Him. When a sentence about the Quran feels casual, cold or clever, it is wrong, and we ask the owner for the words.

## How we name what the app fetches

- **A label says the language, then (Quran):** "Arabic (Quran)", and for a translation or a script "<Language> (Quran)". That is the owner's choice as the most respectful way.
- **We do not say "download the Quran".** The Quran is not a thing that is downloaded; the app fetches a file that carries it. **We do not say "Quranic text" or "the Quran text"** in anything a reader sees. The one place that spells the label is `READING_NAME` (`core/download/ReadingLoad.kt`).
- **No slang, no figures of speech from parcels and downloads:** not "is here", "on its way", "bringing it", "adding it". Plain verbs: downloading, checking the download, adding to the app, ready to read.
- **The check is of the download, never of the Quran.** A failure says the files could not be used, never a word that doubts the Quran.
- **The Quran's letters are never touched** by any of this: [Quran text boundary](../Decisions/quran_Text_Boundary.md).
- **The page of the surahs is "All surahs" (owner, 2026-12-04), not "Quran":** the whole app carries the Quran, so the page is named by what the reader finds there, and its title and every door to it (the main menu row, the player's button and its Go to page) say the same name. It is spelled once, `PageNames.ALL_SURAHS` (`core/model/PageNames.kt`). The view the home's slide brings (the card to continue reading and the recent places) is still titled "Quran" (`HomeWords.QURAN`) and waits for the owner's word.

## Comments and docs

- Write them in the same spirit: plain, warm and sure, with the owner's own words where they carry the reason. Where a string, comment or doc names the Quran, a short line points here (`Brand/honoring_The_Quran.md`).
- Developer terms that already exist (the `QuranText` kind, "Quran text boundary") are names of code and of a rule; they are not what a reader sees. A new name for a reader follows the pattern above.
- In doubt, write the sentence, show it to the owner and let the owner decide. The words that stand are in [the loader](../First_Run/loader.md).

## Still to settle

Some labels still say "Quran text": the credits category and section, the Settings row "Check the text" ("Proof that the Quran text was not changed"), the backup and privacy sentences ("no Quran text"), the Tanzil description and licence line. They need the owner's words, one by one.
