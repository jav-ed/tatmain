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

## One source for all of it

`Code/Development/Icons/quran_book_to_kotlin.py` runs `build_Book_Art` of the Rishta Web repo (`book_Parts.ts`) with bun and writes `core/design/marks/quran/book/QuranBookPaths.kt`: every layer of the book (stand, page edges, page, nine lines of writing with their tints, the cover's outside and inside, the ribbon) as SVG path text with its role, and the cover on its own for the mark. Nothing is redrawn by hand. When the web book changes, run the script again; `--check` says whether the file is current. It needs bun and the Rishta Web checkout (the shortcut is in [internal repo paths](../Setup/internal_Repo_Paths.md)). The motion is copied from the web's `ink_Book.css`, step by step, into `BookMove.kt`.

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

`QuranBook` in `core/design/marks/quran/book/QuranBook.kt`, 176 dp wide (`QURAN_BOOK_WIDTH`, about the 12 rem the web book takes on a phone), the height follows. It is the whole book of the web page, moved as the web moves it:

1. A pen draws the closed book in 2.2 s (the lines, the gold, the cloth's edge go along their paths) and the fills come in behind it.
2. The cover swings over the spine in 14 twelfths of a second while the book slides to the left; when the cover is edge-on its faces swap (the cloth gives way to the inside, and the page it covered appears).
3. The book sinks a little as the cover lands, and comes back.
4. Nine lines of writing are written from their right end to their left, two twelfths of a second apart, each with a soft tint that runs under it and fades.
5. The ribbon drops from the gutter, a hair past its length and back, and the book rests open at its first page.

It plays once and takes about 5.3 s. Startup begins drawing immediately. Reading preferences and the full-page wait give the greeting a moment first. With less motion asked for by the system it is the open book at rest from the start. It is a picture, not a control: it says nothing to a screen reader, and the words beside it do.

- **Where it stands:** the whole-page waiting card of the Arabic (Quran) (`QuranTextComing(withBook = true)`, which `QuranTextPage` uses) places the book below the Bismillah and the words. The reader sees the Bismillah first (owner, 2026-11-03). The book begins to move a beat later (`QURAN_BOOK_WAIT_SECONDS`, 1 s, the web book's `--ink-wait`). The small card for a part of a page (`QuranTextPart`), the loader bar and the rows keep the 32 dp mark or the label.
- **Colours:** the line is the text colour, the cloth and the gold are those of the mark, the gilded page edges and the ribbon are the gold turned paler, the tint under a line is a wash of the app's green over the page (more of it on a dark page), and the paper is the colour of what the book stands on.
- **The files** (`core/design/marks/quran/book/`): `BookMove.kt` is only numbers, the pose of every part at a moment (tested without drawing, `BookMoveTest`); `BookArt.kt` parses the paths once and measures their lengths; `BookInk.kt` is the palette; `BookDraw.kt` draws a pose; `QuranBook.kt` is the composable and its clock, read while drawing so a frame draws again and nothing is composed again.
- **How the pen goes:** a dash of the pen's length on every path, so every contour of a path shows the same distance of itself from its start, which is how the web's pen goes along a path of many contours.
- **Cost.** About 86 KB of path text, parsed and measured on first use, and a dashed stroke of the gilt paths on each frame of the pen. Measured on the owner's Samsung SM-S926B with a debug build (2026-11-03, `dumpsys gfxinfo` over the whole opening of the welcome page): 687 frames, 1.2 % janky, median 5 ms, 99th percentile 19 ms, so the pen is smooth and a release build is faster. If a slower phone shows a slow frame in the pen, draw the contours that are already complete without a dash.
- **Less motion.** With the system setting "remove animations" on, the book is shown open at once (feature Q13); Battery saver does not change it.

## What is not built

- **A replay.** The web book rests, then closes and opens again by itself and when it is touched. Here it plays once. A long wait at the loader would be a reason to add the replay.
- **A bigger or smaller book for other places** (empty states). The width is the caller's; none asks for it yet.

## Rules

- "Icons are Lucide only" has two exceptions: the praying figure and this mark ([DESIGN.md](../../../DESIGN.md)). The owner gave the go on 2026-11-02.
- The lines in the book stand for words. No drawn imitation of Arabic letters, ever ([Quran text boundary](../Decisions/quran_Text_Boundary.md)).
- The mark stands beside the name of the Quran section, the reading pack, a translation and the player. It does not stand on a destructive control (remove, delete, clear), as a bullet, a pattern or a badge, in a spinner, or smaller than a sign can be seen (32 dp beside a name, the height of the line inside a sentence). The book opens calmly once on the full-page wait for Arabic (Quran).
- The mark never stands alone: the word is beside it, or it is in the accessible name ("Quran"), as the `mobile-app-quality` skill asks of every icon. The picture itself says nothing to a screen reader.
- No eight-pointed star in a mark of ours (the star motif is overused).
