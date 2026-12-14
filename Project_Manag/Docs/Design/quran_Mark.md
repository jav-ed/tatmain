# Design: the Quran mark and the Quran book

*The owner's idea of 2026-11-02: a picture of a Quran that is ours, so that a label says "Arabic" with the mark beside it instead of spelling "(Quran)", so that every menu has one clear sign for the Quran section, and so that the book itself opens while the reader waits. All of it is the book of the Rishta Web landing page, drawn in Compose from that site's own generator. This page holds the idea, what it answers, what is built, what is open and the rules.*

## The idea

- The mark is the Quran of the Rishta Web landing page: a book of the kind people give and keep, a green cloth cover with a gold frame, a chain border and a medallion, which opens to lines standing for words, never real letters. It is drawn in code there and is moved with CSS.
- Where a label said "(Quran)" or "Quran text", a screen says the language and shows the mark: "Arabic {mark}", and for a translation "<Language> {mark}".
- Menus and the Quran player and reader carry the same mark as the sign of the Quran section.
- The book opens during [regular startup](Navigation/welcome_Page.md#loading), on the full-page wait for Arabic (Quran) and beneath the greeting on [Reading preferences](Navigation/welcome_Page.md#reading-preferences). The [first welcome](Navigation/welcome_Page.md#the-greeting-and-the-name-tatmain) has its own illustration.

## What it answers

| Question | The mark's answer |
| --- | --- |
| How the reading pack is named on screens | "Arabic {mark}": the mark says what "(Quran)" said, so the word is not spelled |
| The labels still saying "Quran text" (credits, Downloads) | The language and the mark |
| A clear sign for the Quran section in menus | Yes, one mark in every place |
| Plain-text places: a notification, shared text, a backup, a log, an accessibility name, a test | Not answered. A picture cannot go there, so they keep the words, `READING_NAME` ("Arabic (Quran)"). The mark is how the words look on screens, it does not replace the string |
| A translation | The same mark (owner, 2026-11-02). The mark names the section, the Quran, not the file; the list or the heading around it says translation |

## Shared artwork

[The generator](../../../Code/Development/Icons/quran_book_to_kotlin.py) runs `build_Book_Art` from the Rishta Web checkout with bun. It writes the original layers and the small cover mark to [QuranBookPaths.kt](../../../shared/src/commonMain/kotlin/com/example/quran/core/design/marks/quran/book/QuranBookPaths.kt). Use `--check` after the web artwork changes. The checkout is listed in [internal repo paths](../Setup/internal_Repo_Paths.md).

The large illustration reuses the cover, its gilding, the inside ornament, the borders and the abstract rules. Tatmain draws the stand, the curved leaves, the ribbon and the light in Compose. The small mark keeps its own sizing and theme colors.

## The mark (built)

`QuranMark` in `core/design/marks/quran/QuranMark.kt`, 32 dp tall (`QURAN_MARK_HEIGHT`, the owner's pick, 2026-11-02), about 22 dp wide.

- **The real cover, not a drawing of ours.** The cloth, the fine gilt lines and the small gold shapes of the book's cover.
- **A picture whose colours come from the theme.** The cloth is the theme's deep colour (`heroDeep`), the gold is the gold that reads on it (`heroOrnament`), the edge line is the cloth turned dark. It is never tinted by the place it stands in, like the praying figure, and it is not mirrored.
- **Why 32 dp.** The first mark here was a single-colour outline of a closed book with the medallion, in the style of the Lucide icons, and it did not read as a Quran at all: the frame, the border and the cloth are what make the cover recognisable. A solid cover with the ornament cut out was better, and the full cover is best. At 24 dp the fine lines blur into gold texture, at 32 dp the frame, the chain border and the medallion are still seen.
- **Never mirrored.** The cover is the same from either side, and a right-to-left layout leaves the picture as it is.
- **Where it stands today:** the "All surahs" line of the main menu (in a 24 dp column, so the words stay where they were), the same line on the player's page of places, the button in the top corner of the player sheet that opens All surahs (owner, 2026-12-04: the mark is the sign of All surahs, a list icon stood there before; the button's name says it to a screen reader), and the credits kind "Quran text". A row takes it in a slot (`MenuRow(mark = { QuranMark() })`) where an icon would stand. The Downloads hub has no row for the Arabic (Quran), because the app installs it itself, so its icon function stops with a clear message if one is asked for it.
- **Cost.** About 31 KB of path data, parsed once on first use. Its cost on a mid-range phone is unmeasured; measure it before the mark goes into a list that scrolls.

## The label "Arabic {mark}" (built)

`ReadingNameText` in `core/design/marks/quran/ReadingNameText.kt` is `QuranText` for words that may name the reading pack. Where the words hold `READING_NAME`, it draws "Arabic" and the mark in the line, as an inline placeholder: the mark is 1.25 em tall, so it follows the text size (a larger system text size makes it larger), it wraps with the words, and in a line of words it is a sign, not the 32 dp picture of a row. Where closing punctuation follows the mark, a word joiner (zero width) is put between them to hold them together; the Android text engine should honour it, the Skia engine of the desktop preview always allows a break after an inline picture, so there a full stop can still start a line (not yet seen on a phone, [open issues](../../Live_Working/open_Issues.md)). The text a screen reader and a test see is still the whole name, "Arabic (Quran)" (the bracket is the alternate text of the placeholder). Words that do not name the pack are drawn as they are. It stands in the sentences of the loader (the step, the reason it stopped, "ready to read"), the loading banner and the storage legend of the Downloads page. A new place that says the name uses it; the plain string stays for notifications, shared text, a backup, a log and a test.

## The book (built)

[QuranBook](../../../shared/src/commonMain/kotlin/com/example/quran/core/design/marks/quran/book/QuranBook.kt) shows a jade binding on a carved stand from the first frame. This gives even a brief launch a complete picture. The illustration plays once in 4.52 seconds. Reduced motion shows the open book immediately. The picture has no action or spoken label of its own.

| Surface | Timing |
| --- | --- |
| [Regular startup](Navigation/welcome_Page.md#loading) | Motion starts immediately. The app can open at any point in the turn. |
| [Reading preferences](Navigation/welcome_Page.md#reading-preferences) | The closed book rests below the greeting for one second before opening. All choices remain usable. |
| Full-page wait for Arabic (Quran) | The same one-second pause follows the Bismillah. The page opens as soon as the verified reading pack is ready. |

The default width is 176 dp. The compact loading layout uses 106 dp to leave room for larger text. Small loading banners and menu labels keep the small mark.

### How the movement is drawn

In [the book folder](../../../shared/src/commonMain/kotlin/com/example/quran/core/design/marks/quran/book/), `BookArt.kt` parses the ornament once. `BookInk.kt` holds the materials. `BookMove.kt` defines the timing and `BookDraw.kt` draws each pose in depth order. `Binding.kt` turns the board around the spine in perspective. In `Leaves.kt` each leaf bends in strips with the free edge following the spine. The two faces draw separately at the fold. A shared set of buffers belongs to each book instance. The ribbon and a final glint settle after the leaves land.

[BookMoveTest](../../../shared/src/commonTest/kotlin/com/example/quran/core/design/marks/quran/book/BookMoveTest.kt) checks the closed and resting poses and the order of the turns. For a visual review compare both themes at the first frame, the edge-on turn, the page crossing and the end. Verify that no controls move when the book opens.

## Rules

- "Icons are Lucide only" has two exceptions: the praying figure and this mark ([DESIGN.md](../../../DESIGN.md)). The owner gave the go on 2026-11-02.
- The lines in the book stand for words. No drawn imitation of Arabic letters, ever ([Quran text boundary](../Decisions/quran_Text_Boundary.md)).
- The mark stands beside the name of the Quran section, the reading pack, a translation and the player. It does not stand on a destructive control (remove, delete, clear), as a bullet, a pattern or a badge, in a spinner, or smaller than a sign can be seen (32 dp beside a name, the height of the line inside a sentence). The book opens calmly once on the full-page wait for Arabic (Quran).
- The mark never stands alone: the word is beside it, or it is in the accessible name ("Quran"), as the `mobile-app-quality` skill asks of every icon. The picture itself says nothing to a screen reader.
- No eight-pointed star in a mark of ours (the star motif is overused).
