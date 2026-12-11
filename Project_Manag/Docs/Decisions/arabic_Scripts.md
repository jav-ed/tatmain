# Decision: more than one Arabic script, the Indo-Pak first (R18, R5)

**Status (2026-10-21):** the agent's choice after weighing the options below, owner may overrule. **Built the same day** (blocks 1 to 4 below, and block 5 looked at offscreen at 360 by 780 dp, the Madani text beside it). The owner asked on 2026-10-10 for the Indo-Pak script ("we also need indopak") and said on 2026-10-21 that the choices need not exclude each other: where both can be kept, both are kept and the reader chooses in the settings. The text boundary applies in full ([Quran text boundary](quran_Text_Boundary.md)): one verified source per text, imported 1:1 with a checksum, shown exactly as imported. What was found about the sources is in QUL and Tarteel (Quran_Assets, `Project_Manag/Docs/Providers/Collections/qul_Tarteel.md`) and the [feature queue](../../Live_Working/feature_Queue.md).

**Since 2026-12-03 the King Fahd pair below is no longer a choice** (its text lacks signs of the Complex's own copy); it still ships for AlQuran Neo ([why](king_Fahd_Style_Removed.md)).

An Indo-Pak text is **not the Madani text in another font**: its orthography differs, so it needs its own text and the font made for it, and the two travel as a pair.

## The parts and the options

**1. Which Indo-Pak sources**

| Option | For | Against |
| --- | --- | --- |
| King Fahd Complex Nastaleeq (text and font, `HafsNastaleeq Ver10`) | public mirror we already pin for the Hafs font, no login, terms known, a provider we already thank; 6,236 ayat, no end sign, drawn fully by its font; 1.6 MB together | it is the Nastaleeq style, not the Digital Khatt look |
| QUL 566 with the Digital Khatt font (568, OFL) | the clean pair of QUL, a different style | the licence of the text sits behind the QUL login, so it cannot ship until it is known |
| QUL 89 and 90 | the Indo-Pak texts of QUL | both need font 242, "not for distribution without written notice by QuranWBW.com" |

**Mix:** King Fahd Nastaleeq first, since nothing blocked it. The model holds any number of scripts, so QUL 566 with Digital Khatt is one more entry the day its licence is known (and may be a download, 2.2 MB). 89 and 90 stay out: the provider's newer text came with its permission instead ([below](#the-second-indo-pak-text-quranwbwcom-with-alquran-neo-2026-11-30)).

**2. How a choice is stored and shown**

| Option | For | Against |
| --- | --- | --- |
| a second setting "script" beside the font | the two ideas apart | two settings that must agree, and a font that cannot draw the other text |
| **one list of Arabic styles, each style a pair of text and font (chosen)** | one place in the settings (the Arabic font chips grow by one), a font can never meet the wrong text, a new script is one more entry | the chip says "font" while the text changes too, so a note says so |

**3. How the text reaches the screens.** Every screen that shows an ayah to read (the reader, the share and copy text, the card, the comparison, the preview, the Bismillah of the loading banner and the first-run page) takes the text of the chosen script. The Madani text stays the reference for what is not about reading: the word counts, the brand name cut from 13:28, and the search (which always looks in the clean script, as decided).

**4. The Bismillah.** The Tanzil text puts the Bismillah in front of ayah 1 of every surah but 1 and 9; the Nastaleeq text does not. For such a script the surah card shows the Bismillah (the 1:1 text of the script, exactly as imported) for the surahs that have it, so the reader sees what the printed Indo-Pak copy shows, and the recording, which plays the Bismillah first, agrees with the screen.

**5. Bundled or downloaded.** 1.6 MB is small, and a reader who asks for the script should not wait or need a connection: it ships with the app through the same import as the Tanzil text (checked against the manifest at every build, listed in the checksum proof of the text check). A later, larger script may be a download of the fonts kind.

## Built, and what was decided on the way

- **Where it lives:** `ArabicScript` (Madani, IndoPak, and whether the script carries the Bismillah in its first ayah), `KfgqpcJsonParser` (strict: the count of the Quran, the running number of every ayah, no empty text), `Quran.arabicIn(script)` and `Quran.cardBismillah(script, surah)`, `ArabicFont.script`. The text and the font are in `QuranAssetImports.kt`.
- **The choice is a list, not chips (changed 2026-10-21 after the owner's look at the first version):** `ArabicStyleList` in the Fonts page, on the paper with a hairline between the rows, each row the Bismillah of its script in its own font (`LocalArabicSamples`, the text of 1:1 exactly as imported, never typed by us) with the name and the script under it and a thin ring with a tick at the end. The boxed cards and the washed row that were tried first were dropped: the design rules ask for content on the paper and hairlines instead of frames. The note about the text changing is the line "Indo-Pak script, spelled its own way" under the name.
- **Which screens take the script:** the reader list, the sheets of an ayah (compare, card), copy and share of a saved place, the Bismillah of the loading banner. The first-run page keeps the Madani text (the reader has not chosen yet).
- **Search results keep the Madani text.** Their word marks are found by mapping the clean text onto the shown one, which holds for the Madani spelling and not for another orthography. Showing the Indo-Pak text there needs its own mapping, so it is left out and noted in the queue.
- **The recitation** is unchanged: it plays the Bismillah first for the surahs where Tanzil's first ayah carries it, which is the same set the card now draws it for, so sound and screen agree.

## The second Indo-Pak text: QuranWBW.com with AlQuran Neo (2026-11-30)

QuranWBW gave its permission on 2026-11-29, with conditions (Quran_Assets, `Project_Manag/Docs/Permissions/Granted/quran_Wbw.md`), and the owner asked to use it and follow them. It is a fourth style beside the others, not a replacement: the reader chooses. `ArabicScript.IndoPakSigns` and `ArabicFont.AlQuranNeo`, read by the strict `KeyedTextParser`, shipped in the app like the first pair (0.64 MB in the APK).

- **Its font draws its own text and nothing else (condition).** `typography.arabic` is the Quran text of the chosen style and only that. Every other Arabic word (surah, month and prayer names, duas) takes `arabicWords` or `arabicTitle`, which for this style are in the other Indo-Pak font (`ArabicFont.apart`). New code that shows Arabic which is not the text of the reader's script must use those two. The Madani lines of the search use `arabicMadani`, for every style.
- **Its text closes each ayah with its own sign and number** (private characters that only its font draws), so the reader draws no star beside it (`ArabicScript.endsAyah`). A saved ayah has a small gold star without a number after the sign. The sign is kept on the line of the last word, as the star is.
- **The text never leaves its font.** A copied or shared text takes the King Fahd Indo-Pak text (`ArabicScript.apart`), because another app would show boxes for the signs. The Bismillah on the card of a surah and on the loading banner takes it too, because 1:1 of this text carries the number 1. The image card keeps the text: the picture carries the font.
- **Every text that leaves the app names its own publisher** (`ArabicScript.source`). Before, an Indo-Pak copy named Tanzil.
- **Dropped:** replacing the King Fahd pair (it is needed for the words above, and its text can be read in any font); cutting the end signs off and drawing our star (changes the text); the provider's single Bismillah character (it would be typed by us, not imported); a download (we hold no lasting address of the provider, and hosting a copy ourselves was not asked).

## Open

- The Hanafi version of the same text is not taken in.

- The look of Digital Khatt beside Nastaleeq, once 566's licence is known.
- The first pair is not seen on a phone; AlQuran Neo was seen on the Android emulator, not on a phone.
- The Indo-Pak text in the Arabic search results.
