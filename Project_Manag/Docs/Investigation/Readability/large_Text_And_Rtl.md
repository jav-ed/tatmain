# Large text and right to left: what the pictures showed (2026-10-22)

*DESIGN.md asks that every visual change is looked at in "light and dark themes, a narrow phone, a wide window, large text and right-to-left", and until the loading block of the same day no picture could show the last two. The driver has the lines `fontScale: 2.0` and `direction: rtl` now (see [desktop setup](../../Setup/desktop_Setup.md)), so the daily screens were taken at twice the text size and mirrored, and what they showed was mended in one round. The rules that came out of it, the gotchas and what is still open are in the design record, [large text and right to left](../../Design/Navigation/large_Text_And_Rtl.md).*

## At twice the text size

The largest setting of the system on a recent Android phone, in the order of how often a reader meets the page:

- **The list of surahs broke names letter by letter.** The Arabic name, its count and the play ring took the room of the name: "Al-Fa" over "atiha", "Baq" over "ara". The same row is the row of the juz, page and ruku lists and of the saved ayat.
- **The prayer times wrapped the time between its digits** ("05:0" over "2"), because the Arabic name and the time had a column of 96 dp each and the figure grew.
- **The calendar grid broke the names of the days** ("Mo" over "n") and the Hijri number of a cell ran over the Gregorian one below it.
- **Titles took half the screen.** A title of 28 sp is 56 sp at twice the size: "Prayer times" and "Reading goal" wrapped in the top bar, and the date on the home stood on three lines.
- **The words with a glue broke inside the word.** The glue of `NameText` and `NoWidowText` (a word joiner after a hyphen, a no-break space before the last word) makes a piece that can be wider than the line, and then the line breaks inside it: "Saheeh Internationa" over "l".
- **A deep card cut its own text.** The Bismillah of the first-run card (its smallest size was 20 sp, doubled by the text size to 40 dp) lost its last word, and the first line of the "All surahs" row of the menu touched the edge of the card above it.
- **The reader's bar had a column of 60 dp for the name** ("Muna" over "afiqoon"), because its four buttons take 180 dp. On a phone of 320 dp the name of surah 63 wrapped even at the normal size.
- **The facts of a surah in two columns** broke "Medinan" and "revelation" in the middle at twice the size on a phone of 320 dp (seen with the Arabic lines of 34 to 40 sp).
- **The menu line "Prayer times" cut its quiet line** to "Maghrib in..." because it was kept to one line, and the pill of the next prayer on the home touched both edges of the screen.

## Mirrored (`direction: rtl`)

- **The arrows did not turn round.** The back arrow at the right edge pointed away from the page, the chevrons of the rows pointed to the right edge of a mirrored list, and the arrow of the hero card pointed back. The week of the calendar, the order of the columns of a row and the progress bars were already right (they use start and end).
- **The final period of an English sentence stands at the left end of the line** (".Hold an ayah while you read to save it."): the layout direction decides the direction of the paragraph, and the words are English. The answer was to keep the layout of the interface left to right while its words are English.
