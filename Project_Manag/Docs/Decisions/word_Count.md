# Decision: How words are counted

**Decision (2026-10-09, ours, for the surah facts S13):** a word is a piece of an ayah's text between two spaces that holds at least one letter. The count is made from the imported Arabic text by `countWords` in `feature/surahfacts/WordCount.kt`. The text is only read, never changed, and the number is shown beside it ([Quran text boundary](quran_Text_Boundary.md)).

## The rule

- Split the ayah at the space character. Every piece that holds at least one letter (a Unicode letter, which includes the small letters and the stretch character the text uses inside words) is one word.
- The small stop and prostration signs (U+06D6 to U+06DC and U+06E9) stand alone between two spaces in Tanzil's text. They hold no letter, so they are not words. Checked on 2026-10-09: 4,379 such pieces, and no other kind of letterless piece exists.
- **The Bismillah is not counted** where it sits in front of the first ayah of a surah (surahs 2 to 8 and 10 to 114), because the usual counts leave it out. It is the first four words of that ayah, which a test proves against the text of 1:1 for all 112 of them (the letters match also in 95 and 97, whose marks differ, see Arabic text (Quran_Resources, `Project_Manag/Docs/Internal/Categories/arabic_Text.md`)). In Al-Faatiha it is the first ayah and is counted. Surah 9 has none.

## What it gives and how it was checked

- **77,433 words in the whole Quran** from Tanzil's Uthmani text (`SurahFactsTest` holds the number).
- **Against a published list.** The Quran.com word list (the open `verses/by_chapter` API with `words=true`, words of type `word`) has 77,429. Our count was compared ayah by ayah on 2026-10-09 and agrees in 6,232 of 6,236 ayat. The four that differ, by one word each, are 2:181, 8:6, 13:37 and 37:130: Tanzil's text has a space inside what the Quran.com list writes as one word (the letters are the same when the two pieces are joined). So the rule is right and the four are a matter of how the two sources space their text. Only numbers were kept from that check, none of the list's text.
- The usual figure quoted for the Quran is about 77,430, and sources differ by a few words because of such spacing, so every count is stated with its rule, as here.
- Well-known surahs match the figures people know: Al-Faatiha 29, Al-Asr 14, Al-Kawthar 10, Al-Ikhlaas 15 (all in `SurahFactsTest`).

## Letters are not counted

The facts page shows no number of letters. A letter needs a rule for each sign: the stretch character, the small waw and yeh, the dagger alef and the doubling mark each count in some conventions and not in others, and the published totals differ widely. With the same checks as above the rule would have to be chosen by the owner first. If the owner wants it, the way is the same: write the rule here, count, and compare with a published list.
