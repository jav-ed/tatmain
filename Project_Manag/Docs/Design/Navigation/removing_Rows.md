# Removing a note, a saved ayah or a place of a collection (2026-12-11)

*How a row of the reader's own things is taken away: nothing on the row, a slide of the finger or a hold, and a question for a note. Read it before adding a list of things the reader gathered or wrote.*

## What it is

The three lists that hold what the reader gathered or wrote (Notes, Saved ayat, the page of one collection) carry only content: the place in gold and the words, no bin, star or cross at the end of a row. A row is taken away in two ways:

- **A slide of the finger** toward the start of the line moves the row aside and uncovers one word at its end, "Delete" for a note and "Remove" for a place. A tap on the row while it is aside puts it back.
- **A hold** on the row opens a small sheet of the app (the one the All surahs page opens for a held row) with the place on top.

What follows depends on what the row is. **A note holds the reader's own words, so it always asks:** a hold opens the question at once ("Delete this note?", Delete and Keep), and a tap on the uncovered word opens the same sheet. **A place the reader gathered (a saved ayah, a place of a collection) asks nothing:** a tap on the uncovered "Remove" takes it out, and the sheet of a hold is the place, "Remove" and "Close". Both gestures are deliberate and a place is saved again with one hold. A place of a collection stays saved where it is saved.

A screen reader gets the same word as an action of the row ("Delete the note on Al-Baqara · ayah 34"), so nothing depends on a gesture, and a desktop, which has no slide, uses the hold.

## Why this and not the others

| Option | Verdict |
| --- | --- |
| The bin, star or cross at the end of every row (before) | As strong as the words of the note: a list of three notes showed three bins. The page was its controls. |
| A slide only, as in mail apps | Hidden from many readers and absent on a desktop. Taken together with the hold. |
| A hold only | Always found by a screen reader, but a reader who knows the slide expects it. |
| A small menu that floats at the finger (a dropdown) | The app draws no floating menus and a sheet is how every other hold is answered, so the hold answers in the same way. |
| **A slide and a hold; a question only for a note (taken)** | The rows are bare, one component serves all three lists, and the question stands where the reader's own words are at risk (an earlier draft asked for the places too and put a menu sheet before the question: two sheets for one act). |

No red: the app has no danger colour, the word is in ink like every other word of the page.

## Where it is

`RemovableRow` (the slide, the word and the action for a screen reader), `RemoveSheet` and `RemoveAsk` (the hold; a `RemoveAsk` with a question opens on it, one without is the small menu) are in `core/design/components/rows/remove/`. A page wraps its list in a `Box` with `RemoveSheet` over it, as the All surahs page does for `PlaceSheet`, and gives each row a `RemoveAsk`. The rows carry the page margin themselves (`sidePadding = 0`), so a row slides to the edge of the screen. `RemoveWithConfirm` stays for what is not a row of a list (stopping a goal, deleting a collection, a saved place of the prayer times).

The tests are `NoteFlowTest` (hold and slide), `CollectionFlowTest`, `RangeFlowTest` and `AppFlowTest`.
