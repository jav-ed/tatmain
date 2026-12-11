# Decision: the King Fahd Indo-Pak style is no longer a choice

**Status (owner, 2026-12-03):** taken out of the Arabic styles in the settings. The reader chooses between Amiri Quran, Uthmanic Hafs and AlQuran Neo; AlQuran Neo is the Indo-Pak style. The first Indo-Pak pair and why it was taken in: [More than one Arabic script](arabic_Scripts.md).

## Why

The style was the King Fahd Complex's Hafs Nastaleeq text with its font, from a public mirror's JSON. Its letters and vowel marks equal the Complex's own document in all 6,236 ayat, but 7,970 signs of that document are missing from it, about 5,211 inside the ayat. They lie in the font's own range of signs (U+FB50 to U+FDFF), very likely the stop signs. A reader of the printed Indo-Pak copy relies on them, and we may not add them ourselves ([Quran text boundary](quran_Text_Boundary.md)). Evidence: Quran_Assets, `Project_Manag/Docs/Providers/Text_And_Fonts/king_Fahd_Complex.md`.

## What stays in the app, and why

The text and its font still ship, unseen as a choice, because AlQuran Neo needs them where its own text may not go without its font (`ArabicFont.apart`, `ArabicScript.apart`): the copied and shared text, the Bismillah of a surah card and the loading banner, and every Arabic word that is not the Quran (names of surahs, months and prayers, duas). There the missing signs matter less: another app could not draw AlQuran Neo's signs either. Its credit stays, since the files ship.

- `ArabicFont.choices` is the list the settings show; `HafsNastaleeq` stays in the enum only for `apart`.
- A reader who had chosen it reads AlQuran Neo after the update (`ArabicFont.stillChosen`, read in `SettingsStore`).

## Options dropped

- **Keep it, with a note that signs are missing:** a reader would still be shown a copy that is not the printed one.
- **Remove the text and font entirely:** AlQuran Neo would lose its copy text, its card Bismillah and the font of its other Arabic words.
- **Import the Complex's own document:** a new import, only on the owner's word; it may bring the style back.
