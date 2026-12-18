# Decision: the King Fahd Indo-Pak style is no longer a choice

**Status (owner, 2026-12-03):** taken out of the Arabic styles in the settings. The reader chooses between Amiri Quran, Uthmanic Hafs and AlQuran Neo; AlQuran Neo is the Indo-Pak style. The first Indo-Pak pair and why it was taken in: [More than one Arabic script](arabic_Scripts.md).

## Why

The style was the King Fahd Complex's Hafs Nastaleeq text with its font, from a public mirror's JSON. Its letters and vowel marks equal the Complex's own document in all 6,236 ayat, but 7,970 signs of that document are missing from it, about 5,211 inside the ayat. They lie in the font's own range of signs (U+FB50 to U+FDFF), very likely the stop signs. A reader of the printed Indo-Pak copy relies on them, and we may not add them ourselves ([Quran text boundary](quran_Text_Boundary.md)). Evidence: Quran_Resources, `Project_Manag/Docs/External/Providers/Text_And_Fonts/king_Fahd_Complex.md`.

## What the app uses instead

On 2026-12-14 the owner retired the mirrored Nastaleeq JSON from the app. It is absent from the import list, runtime model and bundled file checks. There is no separate download. The original remains in Quran_Resources.

- Copying or sharing plain text uses the verified Tanzil Madani edition and its credit for every reading style. A recipient may have no font for QuranWBW’s signs.
- The standalone Bismillah on the welcome page, loading banner and surah cards comes from Tanzil at 1:1. The accompanying typeface is the Madani one. The rules for when a surah needs a separate opening stay the same.
- The Indo-Pak reader, style preview and image cards keep QuranWBW’s unchanged edition with AlQuran Neo, including its signs. The separate Hafs Nastaleeq font remains for names and headings.
- `ArabicFont.fromSaved` recognises the former setting and selects AlQuran Neo. Unknown values still stop the load.

Use `CopiedAyahTest` to check the source, credit and openings for each style, and `BundledTextCheckTest` to check the exact file list.
