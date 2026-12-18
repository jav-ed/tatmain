# Decision: more than one Arabic script, the Indo-Pak first (R18, R5)

**Status (2026-10-21):** the agent's choice after weighing the options below, owner may overrule. **Built the same day** (blocks 1 to 4 below, and block 5 looked at offscreen at 360 by 780 dp, the Madani text beside it). The owner asked on 2026-10-10 for the Indo-Pak script ("we also need indopak") and said on 2026-10-21 that the choices need not exclude each other: where both can be kept, both are kept and the reader chooses in the settings. The text boundary applies in full ([Quran text boundary](quran_Text_Boundary.md)): one verified source per text, imported 1:1 with a checksum, shown exactly as imported. What was found about the sources is in QUL and Tarteel (Quran_Resources, `Project_Manag/Docs/External/Providers/Collections/qul_Tarteel.md`) and the [feature queue](../../Live_Working/feature_Queue.md).

**Current decision, 2026-12-14.** The app offers the Madani edition from Tanzil and the Indo-Pak edition from QuranWBW. The [Nastaleeq JSON was retired](king_Fahd_Style_Removed.md). The earlier options below explain how we chose the editions.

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

**4. The Bismillah.** When the Indo-Pak reader needs a separate opening, the header shows the verified Tanzil ayah at 1:1, except in surahs 1 and 9. The Madani reader already has the opening in the imported text wherever it belongs.

**5. Bundled or downloaded.** The app installs the Tanzil reading files on first start. The Indo-Pak edition from QuranWBW and its matching font ship together, checked against the manifest at build time.

## Built, and what was decided on the way

- **Where it lives.** `QuranRepository` reads the verified editions. `Quran.arabicIn` selects the edition for a reading style. `Quran.bismillah` and `Quran.cardBismillah` supply standalone openings.
- **Style previews.** Each row of `ArabicStyleList` previews the full first ayah of its own edition in the matching typeface. `LocalArabicSamples` provides the verified text once loaded.
- **Reading and sharing.** The reader, comparison sheet and image cards use the selected edition. Plain text, the loading banner and the welcome page use Tanzil.
- **Search results keep the Madani text.** Their word marks are found by mapping the clean text onto the shown one, which holds for the Madani spelling and not for another orthography. Showing the Indo-Pak text there needs its own mapping, so it is left out and noted in the queue.
- **The recitation** is unchanged: it plays the Bismillah first for the surahs where Tanzil's first ayah carries it, which is the same set the card now draws it for, so sound and screen agree.

## The second Indo-Pak text: QuranWBW.com with AlQuran Neo (2026-11-30)

QuranWBW gave permission on 2026-11-29 with conditions (Quran_Resources, `Project_Manag/Docs/External/Permissions/Granted/quran_Wbw.md`). Its edition is read by `KeyedTextParser` and displayed with `ArabicFont.AlQuranNeo`.

- **The font stays with its edition.** Use `typography.arabic` for the chosen edition, `arabicWords` and `arabicTitle` for names and headings, and `bismillah` for the standalone opening. `ArabicFont.wordsFamily` supplies the supporting face. Madani search results use `arabicMadani`.
- **Its text closes each ayah with its own sign and number** (private characters that only its font draws), so the reader draws no star beside it (`ArabicScript.endsAyah`). A saved ayah has a small gold star without a number after the sign. The sign is kept on the line of the last word, as the star is.
- **Plain text travels without its font.** `passageText` always uses the unchanged Tanzil passages so another app need not have AlQuran Neo installed. Image cards carry the selected typeface in the picture.
- **Credits follow the source.** Plain text names Tanzil. Each image credits the publisher of its displayed edition.
- **Rejected options.** Removing signs or constructing an opening would change the imported words. Fetching the retired JSON would add another dependency for a purpose Tanzil already serves.

## Open

- The Hanafi version of the same text is not taken in.

- The look of Digital Khatt beside Nastaleeq, once 566's licence is known.
- The first pair is not seen on a phone; AlQuran Neo was seen on the Android emulator, not on a phone.
- The Indo-Pak text in the Arabic search results.
